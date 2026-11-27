package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class RecyclerBar extends VerticalLayout implements VisualObject {

    private static final double TIMER_TEXT_SCALE = 0.16;
    private static final double TIMER_TEXT_PADDING = 1;

    private long receivedAt;
    private RecyclerBarData data;

    private final Text title = new Text()
            .setFont(Font.MINECRAFT_TEN_V2)
            .setScale(0.36)
            .setPosZ(-0.02);
    private final VerticalLayout stocks = new VerticalLayout();
    private final ProgressBar progress = new ProgressBar()
            .setCarveSize(0.5)
            .setOutline(4)
            .setPosZ(-0.02);
    private final Text idle = new Text(NewYearI18n.RECYCLER_RECYCLER_BAR_IDLE)
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(0.24)
            .setPosZ(-0.02)
            .setEnabled(false);
    private final Text ready = new Text()
            .setScale(0.24)
            .setPosZ(-0.02);

    public RecyclerBar() {
        progress.getBar()
                .setPosZ(-0.02);
        progress.getTextElement()
                .setScale(TIMER_TEXT_SCALE)
                .setPosZ(-0.04);

        VerticalLayout titleContainer = new VerticalLayout()
                .setInset(new V3(0, 1))
                .setOriginAndAlign(Relative.CENTER)
                .addChild(title);

        setInset(2);
        setSpacing(2);
        setCarveSize(1);
        setOutline(4);
        setColor(Palette.WORLD_GRAY);
        setOrigin(new V3(0.5, 0.5, 0.5));
        addChild(titleContainer, progress, idle, stocks, ready);

        registerEvent(PreTickEvent.class, event -> updateClock());
    }

    @Override
    public UUID getObjectId() {
        return data.getId();
    }

    public void applyData(RecyclerBarData data) {
        this.data = data;
        receivedAt = System.currentTimeMillis();

        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        title.setValue(data.getTitle());
        rebuildStocks();
        rebuildCurrent();
        updateReadyText();

        updateClock();

        setRenderSize(VisualUtils.rotateSize(getSize(), getRotation()));
    }

    private double contentWidth() {
        double width = 0;
        for (AbstractElement<?> child : children) {
            if (child == progress || !child.isEnabled()) continue;
            width = Math.max(width, child.getScaledSize().getX());
        }
        return width;
    }

    private void rebuildStocks() {
        stocks.clearChildren();
        if (data.getStocks().isEmpty()) {
            return;
        }

        for (RecyclerItemView item : data.getStocks()) {
            AbstractElement<?> icon = new CompoundDisplay()
                    .setSize(new V3(5, 5))
                    .setPosZ(-0.02)
                    .apply(item.getDisplay());

            Text count = new Text(SimulatorI18n.of(NewYearI18n.RECYCLER_ITEM_COUNT,
                    item.getDisplayName(),
                    item.getCount().getFormatted()
            ))
                    .setScale(0.16)
                    .setPosZ(-0.02);

            HorizontalLayout layout = new HorizontalLayout()
                    .setSpacing(1)
                    .addChild(icon, count);
            stocks.addChild(layout);
        }
    }

    private void rebuildCurrent() {
        RecyclerItemView input = data.getCurrentInput();
        RecyclerItemView output = data.getCurrentOutput();

        if (input == null || output == null) {
            progress.stopTimer();
            progress.setProgressInstant(0);
            return;
        }

        long elapsed = Math.max(0, data.getSnapshotAt() - data.getActiveStartedAt());
        long remaining = Math.max(0, data.getActiveFinishesAt() - data.getSnapshotAt());

        double duration = (double) elapsed + remaining;
        progress.setProgressInstant(duration > 0 ? remaining / duration : 0);
        progress.setTimer(receivedAt - elapsed, receivedAt + remaining);
    }

    private void updateReadyText() {
        if (data.getReadyCount() != null
                && data.getReadyCount().greaterThan(0)) {
            ready.setValue(SimulatorI18n.of(NewYearI18n.RECYCLER_RECYCLER_BAR_WAITING_SPACE, data.getReadyCount().getFormatted()));
            ready.setEnabled(true);
        } else {
            ready.setEnabled(false);
        }
    }

    private void updateClock() {
        if (data == null) return;

        long elapsed = Math.max(0, System.currentTimeMillis() - receivedAt);
        long remaining = Math.max(0, data.getRemainingMillis() - elapsed);

        boolean working = remaining > 0;

        boolean visibilityChanged = progress.isEnabled() != working;
        if (visibilityChanged) {
            progress.setEnabled(working);
            idle.setEnabled(!working);
        }

        if (working) {
            String text = SimulatorI18n.of(NewYearI18n.RECYCLER_RECYCLER_BAR_WORKING, formatTime(remaining));
            progress.setText(TextUtil.getLocalizedText(text));
        }

        double width = contentWidth();
        if (working) {
            width = Math.max(width, progress.getTextElement().getScaledSize().getX() + 2 * TIMER_TEXT_PADDING);
        }
        boolean widthChanged = Double.compare(progress.getSizeX(), width) != 0;
        if (widthChanged) {
            progress.setSize(new V3(width, 4));
        }
        if (visibilityChanged || widthChanged) {
            setRenderSize(VisualUtils.rotateSize(getSize(), getRotation()));
        }
    }

    private String formatTime(long millis) {
        if (millis < TimeUnit.MINUTES.toMillis(1)) {
            return TextUtil.getLocalizedText(
                    TimeUtils.formatDurationPrecise(TimeUnit.MILLISECONDS, millis, 1));
        }
        return TextUtil.getLocalizedText(
                TimeUtils.formatDuration(TimeUnit.MILLISECONDS, millis));
    }
}

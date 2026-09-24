package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class RecyclerBar extends VerticalLayout implements VisualObject {

    private long receivedAt;
    private RecyclerBarData data;

    private final Text title = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(0.24)
            .setPosZ(-0.02);

    private final VerticalLayout stocks = new VerticalLayout();
    private final ProgressBar progress = new ProgressBar();

    private final Text totalTime = new Text()
            .setScale(0.18)
            .setPosZ(-0.02);

    private final Text ready = new Text()
            .setScale(0.18)
            .setPosZ(-0.02);

    public RecyclerBar() {
        stocks.setSpacing(-3);

        progress.setAutoTextOnTimer(false);
        progress.setCarveSize(1);
        progress.setOutline(4);
        progress.setPosY(-2).setPosZ(-0.02);
        progress.getBar().setPosZ(-0.02);
        progress.getTextElement()
                .setScale(0.15)
                .setPosZ(-0.03);

        setInset(3);
        setSpacing(1);
        setColor(Palette.GREY_DARK);
        setCarveSize(2);
        setOrigin(new V3(0.5, 0.5, 0.5));

        VerticalLayout titleContainer = new VerticalLayout()
                .setInset(new V3(0, 1))
                .setOriginAndAlign(Relative.CENTER)
                .addChild(title);

        addChild(titleContainer, stocks, progress, totalTime, ready);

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

        double width = data.getSize()[0] * 16;
        double height = data.getSize()[1] * 16;

        progress.setSize(new V3(width * 1.2, height * 0.6));
        setRenderSize(new V3(width + 48, 96, width + 48));

        title.setValue(data.getTitle());
        rebuildStocks();
        rebuildCurrent();

        updateReadyText();
        updateClock();
    }

    private void rebuildStocks() {
        stocks.clearChildren();

        if (data.getStocks().isEmpty()) {
            return;
        }

        RecyclerItemView currentInput = data.getCurrentInput();

        for (RecyclerItemView item : data.getStocks()) {
            boolean current = currentInput != null
                    && currentInput.getName().equals(item.getName())
                    && currentInput.getLevel() == item.getLevel();

            AbstractElement<?> icon = icon(item.getDisplay(), 7, 0);

            Text marker = new Text(current ? "§f▶" : " ")
                    .setFont(Font.MINECRAFT_FIVE)
                    .setScale(0.13)
                    .setPosY(0.2)
                    .setPosZ(-0.02);

            Text count = new Text(
                    item.getDisplayName()
                            + " §7(Ур. "
                            + item.getLevel()
                            + ") §f×"
                            + item.getCount().getFormatted()
            )
                    .setFont(Font.MINECRAFT_FIVE)
                    .setScale(0.16)
                    .setPosZ(-0.02);

            icon.registerEvent(PostRenderEvent.class, event -> GlStateManager.enableDepth());
            stocks.addChild(new HorizontalLayout().setSpacing(1).addChild(icon, marker, count));
        }
    }

    private void rebuildCurrent() {
        RecyclerItemView input = data.getCurrentInput();
        RecyclerItemView output = data.getCurrentOutput();
        boolean active = input != null && output != null;

        progress.setEnabled(active);

        if (!active) {
            return;
        }

        long elapsed = Math.max(
                0,
                data.getSnapshotAt() - data.getActiveStartedAt()
        );

        long remaining = Math.max(
                0,
                data.getActiveFinishesAt() - data.getSnapshotAt()
        );

        progress.setTimer(
                receivedAt - elapsed,
                receivedAt + remaining
        );
    }

    private AbstractElement<?> icon(Display display, int size, int offsetX) {
        if (display instanceof ItemDisplay) {
            WorldCompoundDisplay icon = new WorldCompoundDisplay()
                    .setSize(new V3(size, size))
                    .setPos(new V3(offsetX, 2, -0.06))
                    .apply(display);
            icon.getItemRender()
                    .setSize(new V3(48, 48))
                    .setPos(new V3(3, -1, -0.02));

            icon.setRenderSize(new V3(48, 48, 48));
            return icon;
        }

        return new CompoundDisplay()
                .setSize(new V3(size, size))
                .setPos(new V3(offsetX, -2.5, 0))
                .apply(display);
    }

    private void updateReadyText() {
        if (data.getReadyCount() != null
                && data.getReadyCount().greaterThan(0)) {
            ready.setValue(
                    "Готово, ожидает места: "
                            + data.getReadyCount().getFormatted()
            );
            ready.setEnabled(true);
        } else {
            ready.setEnabled(false);
        }
    }

    private void updateClock() {
        if (data == null) return;

        long elapsed = Math.max(0, System.currentTimeMillis() - receivedAt);
        long remaining = Math.max(0, data.getRemainingMillis() - elapsed);

        totalTime.setValue(
                remaining > 0
                        ? "Осталось всего: " + formatTime(remaining)
                        : "Переработчик свободен"
        );

        if (progress.isEnabled()) {
            long currentRemaining = Math.max(0, progress.getTimerEnd() - System.currentTimeMillis());

            progress.setText(formatTime(currentRemaining));
        }
    }

    private String formatTime(long millis) {
        if (millis < TimeUnit.MINUTES.toMillis(1)) {
            return TimeUtils.formatDurationPrecise(TimeUnit.MILLISECONDS, millis, 1);
        }

        return TimeUtils.formatDuration(TimeUnit.MILLISECONDS, millis);
    }
}
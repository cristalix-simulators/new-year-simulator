package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.SimulatorTexture;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class ToyMachinePossibleToys extends Container {

    static final int COLUMNS = 5;
    static final int ROWS = 2;
    static final V3 ELEMENT_SIZE = new V3(108, 138);
    private static final double SPACING = 10;
    private static final DecimalFormat CHANCE_FORMAT = new DecimalFormat("#.##");
    private final VerticalScrollView<GridLayout> scroll = new VerticalScrollView<>(GridLayout.class)
            .setSize(new V3(
                    COLUMNS * ELEMENT_SIZE.getX() + SPACING * (COLUMNS - 1),
                    ROWS * ELEMENT_SIZE.getY() + SPACING * (ROWS - 1)
            ));
    private final Text empty = new Text(NewYearI18n.TOY_TOY_MACHINE_POSSIBLE_TOYS_EMPTY)
            .setColor(NewYearMenuTheme.MUTED).setOriginAndAlign(Relative.CENTER);
    private final Map<Integer, CompoundDisplay> models = new HashMap<>();
    private final Map<String, Image> banImages = new HashMap<>();
    private final List<Integer> animated = new ArrayList<>();
    private boolean running;
    private long startedAt;
    private long durationMillis;
    private Runnable completed;

    ToyMachinePossibleToys() {
        scroll.setDisableBarOnInactive(true);
        scroll.getLayout().setColumns(COLUMNS).setSpacing(SPACING);
        Wrapper wrapper = new Wrapper(scroll);
        setSize(wrapper.getSize());
        addChild(wrapper, empty);
    }

    void setSlots(List<ToyMachineMenuPayload.Slot> slots, boolean banEnabled,
                  Consumer<String> toggleBan) {
        double progress = scroll.getScrollProgress();
        reset();
        scroll.clearChildren();
        models.clear();
        banImages.clear();
        List<ToyMachineMenuPayload.Slot> sortedSlots = new ArrayList<>(slots);
        sortedSlots.sort(Comparator.comparingDouble(ToyMachineMenuPayload.Slot::getChance).reversed());
        for (ToyMachineMenuPayload.Slot slot : sortedSlots) {
            String chance = CHANCE_FORMAT.format(slot.getChance()) + "%";
            CompoundDisplay model = new CompoundDisplay()
                    .setSize(new V3(64, 64))
                    .setPosY(36)
                    .setOriginAndAlign(Relative.TOP)
                    .setInteractive(false)
                    .apply(slot.getDisplay());
            CarvedRectangle chanceCarved = new CarvedRectangle()
                    .setCarveCorners(false, false, true, true)
                    .setCarveOutlines(false, false, false, false)
                    .setColor(Palette.BLACK_28)
                    .setSize(new V3(ELEMENT_SIZE.getX() - 4, 30))
                    .setPosY(-2)
                    .setOriginAndAlign(Relative.BOTTOM)
                    .setInteractive(false)
                    .addChild(new Text(chance).setOriginAndAlign(Relative.CENTER));
            Button element = new Button()
                    .setButtonColorInstant(NewYearMenuTheme.ITEM)
                    .setSize(ELEMENT_SIZE)
                    .addChild(model, chanceCarved);
            element.setOutlineGradientHeight(0.6);
            element.setOutlineGradientColor(HasRarityElement.fromRarity(slot.getRarity()));
            List<String> lines = new ArrayList<>();
            lines.add(SimulatorI18n.of("i18n.simulator.common.rarity.label", slot.getRarity().getColoredDisplayName()));
            lines.add(SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_POSSIBLE_TOYS_DROP_CHANCE, chance));
            lines.add("\u0000nye-description");
            lines.add(NewYearI18n.TOY_TOY_MACHINE_POSSIBLE_TOYS_RANDOM_STATS_HINT);
            if (banEnabled) {
                element.clearEventListeners(MouseClickEvent.class);
                element.registerEvent(MouseClickEvent.class, event -> {
                    if (event.getMouse() == 1) toggleBan.accept(slot.getName());
                });
                Image ban = new Image(SimulatorTexture.BAN)
                        .setSize(new V3(72, 72))
                        .setPosY(30)
                        .setOriginAndAlign(Relative.TOP)
                        .setInteractive(false)
                        .setEnabled(slot.isBanned());
                banImages.put(slot.getName(), ban);
                element.addChild(ban);
            }
            NewYearTooltips.content(element, SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, slot.getRarity().getTextColor(), slot.getDisplayName()),
                    lines, NewYearTooltips.Style.CHRISTMAS_1);
            models.put(slot.getIndex(), model);
            scroll.addChild(element);
        }
        empty.setEnabled(slots.isEmpty());
        scroll.setScrollProgress(progress);
    }

    void updateBans(List<ToyMachineMenuPayload.Slot> slots) {
        for (ToyMachineMenuPayload.Slot slot : slots) {
            Image ban = banImages.get(slot.getName());
            if (ban != null) {
                ban.setEnabled(slot.isBanned());
            }
        }
    }

    void resetScroll() {
        scroll.setScrollProgress(0);
    }

    void animate(List<Integer> indices, long millis, Runnable completed) {
        reset();
        animated.addAll(indices);
        this.completed = completed;
        durationMillis = Math.max(1, millis);
        startedAt = System.nanoTime();
        running = true;
    }

    void tick() {
        if (!running) {
            return;
        }
        double elapsed = (System.nanoTime() - startedAt) / 1_000_000.0;
        double progress = Math.min(1, elapsed / durationMillis);
        for (Map.Entry<Integer, CompoundDisplay> entry : models.entrySet()) {
            int order = animated.indexOf(entry.getKey());
            if (order >= 0) {
                double local = Math.max(0, Math.min(1, (progress - Math.min(order, 5) * .06) / .65));
                entry.getValue().setScale(1 + Math.sin(local * Math.PI) * .15);
            }
        }
        if (progress >= 1) {
            Runnable callback = completed;
            reset();
            if (callback != null) {
                callback.run();
            }
        }
    }

    void reset() {
        running = false;
        completed = null;
        animated.clear();
        for (CompoundDisplay model : models.values()) {
            model.setScale(1);
        }
    }
}

package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.ToDoubleFunction;

final class ToyMachineScene extends Container {

    private static final double GAP = 12;
    private static final double CARD_HEIGHT = 172;
    private final IntConsumer onSelect;
    private final List<Card> cards = new ArrayList<>();
    private final List<Integer> selected = new ArrayList<>();
    private final List<Integer> animated = new ArrayList<>();
    private boolean selectable;
    private boolean running;
    private boolean results;
    private long startedAt;
    private long durationMillis;
    private Runnable completed;

    ToyMachineScene(IntConsumer onSelect) {
        this(678, onSelect);
    }

    ToyMachineScene(double width, IntConsumer onSelect) {
        this.onSelect = onSelect;
        setSize(new V3(width, 356));
    }

    void setSlots(List<ToyMachineMenuPayload.Slot> slots) {
        reset();
        results = false;
        clearChildren();
        cards.clear();
        int columns = 4;
        double width = (getSizeX() - (columns - 1) * GAP) / columns;
        int rows = Math.max(1, (slots.size() + columns - 1) / columns);
        setSizeY(rows * CARD_HEIGHT + (rows - 1) * GAP);

        for (int i = 0; i < slots.size(); i++) {
            final ToyMachineMenuPayload.Slot slot = slots.get(i);
            Button button = new Button()
                    .setSize(new V3(width, CARD_HEIGHT))
                    .setPos(new V3((i % columns) * (width + GAP),
                            (i / columns) * (CARD_HEIGHT + GAP)))
                    .setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
            CompoundDisplay model = new CompoundDisplay()
                    .setSize(new V3(112, 108))
                    .setPos(new V3((width - 112) / 2, 6))
                    .setInteractive(false)
                    .apply(slot.getDisplay());
            Text name = centered("", width / 2, 116, .9);
            setWrappedName(name, slot.getDisplayName(), width - 24, .9);
            Text check = centered("\uE0EB", width - 18, 10, .85)
                    .setColor(NewYearMenuTheme.TITLE)
                    .setEnabled(false);
            button.addChild(model, name, check);
            Card card = new Card(button, model, check, slot.getIndex());
            cards.add(card);
            addChild(button);
            button.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (selectable && !running && !results) {
                    onSelect.accept(slot.getIndex());
                }
            });
            NewYearTooltips.text(button, slot.getDisplayName() + "\n§7Редкость, вес и состояние откроются после получения");
        }
        if (slots.isEmpty()) {
            addChild(centered("В автомате пока нет игрушек", getSizeX() / 2, 70, 1));
        }
        updateSelection();
    }

    void showResults(List<Toy> toys) {
        reset();
        results = true;
        clearChildren();
        cards.clear();
        int columns = Math.max(1, Math.min(5, toys.size()));
        double width = (getSizeX() - (columns - 1) * GAP) / columns;
        setSizeY(356);

        for (int i = 0; i < toys.size(); i++) {
            Toy toy = toys.get(i);
            Container column = new Container()
                    .setSize(new V3(width, 288))
                    .setPos(new V3(i * (width + GAP), 28));
            Color rarityColor = HasRarityElement.fromRarity(toy.getRarity());
            Color accent = rarityColor == null
                    ? NewYearMenuTheme.TITLE.clone() : rarityColor.clone();
            Image rays = new Image(SimulatorTexture.SPIN)
                    .setSize(new V3(160, 160))
                    .setOrigin(Relative.CENTER)
                    .setPos(new V3(width / 2, 65))
                    .setColor(accent)
                    .setInteractive(false);
            CompoundDisplay model = new CompoundDisplay()
                    .setSize(new V3(120, 116))
                    .setPos(new V3((width - 120) / 2, 4))
                    .apply(toy);
            Text name = centered("", width / 2, 132, .9);
            setWrappedName(name, toy.getDisplayName(), width - 20, .9);
            Container details = new Container().setSize(new V3(width, 100))
                    .setPos(new V3(0, 192));
            details.addChild(
                    centered(toy.getRarity().getTextColor() + toy.getRarity().getDisplayName(), width / 2, 0, .95),
                    centered(String.format(Locale.US, "Вес: %.2f кг", toy.getWeight()),
                            width / 2, 28, .9),
                    centered(toy.getCondition().getColor() + toy.getCondition().getDisplayName(), width / 2, 56, .85)
            );
            Card card = new Card(column, model, null, -1);
            card.rays = rays;
            card.name = name;
            card.details = details;
            card.delay = i * 90;
            card.modelX = (width - 120) / 2;
            card.modelY = 4;
            card.centerX = width / 2;
            card.sparks = new Rectangle[12];
            column.addChild(rays);
            for (int p = 0; p < card.sparks.length; p++) {
                Rectangle spark = new Rectangle().setSize(new V3(3, 3))
                        .setColor(accent.clone()).setInteractive(false);
                card.sparks[p] = spark;
                column.addChild(spark);
            }
            column.addChild(model, name, details);
            cards.add(card);
            addChild(column);
            NewYearTooltips.item(model, () -> toy);
            reveal(card, -1);
        }
        startedAt = System.nanoTime();
    }

    void setSelection(Collection<Integer> indices) {
        selected.clear();
        selected.addAll(indices);
        if (!results) {
            updateSelection();
        }
    }

    void setSelectable(boolean value) {
        selectable = value;
        for (Card card : cards) {
            if (card.root instanceof Button) {
                card.root.setInteractive(value && !running && !results);
            }
        }
    }

    void animate(List<Integer> indices, long millis, Runnable completed) {
        reset();
        animated.addAll(indices);
        this.completed = completed;
        durationMillis = Math.max(1, millis);
        startedAt = System.nanoTime();
        running = true;
        setSelectable(false);
    }

    void tick() {
        double elapsed = (System.nanoTime() - startedAt) / 1_000_000.0;
        if (results) {
            for (Card card : cards) {
                if (!card.revealed) {
                    reveal(card, elapsed - card.delay);
                }
            }
            return;
        }
        if (!running) {
            return;
        }
        double progress = Math.min(1, elapsed / durationMillis);
        for (Card card : cards) {
            int order = animated.indexOf(card.slot);
            if (order >= 0) {
                double local = clamp((progress - order * .06) / .65);
                card.model.setScale(1 + Math.sin(local * Math.PI) * .12);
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
        for (Card card : cards) {
            card.model.setScale(1);
        }
    }

    private void updateSelection() {
        for (Card card : cards) {
            boolean chosen = selected.contains(card.slot);
            ((Button) card.root).setButtonColorInstant(
                    chosen ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
            card.check.setEnabled(chosen);
        }
    }

    private static void reveal(Card card, double elapsed) {
        double t = clamp(elapsed / 420);
        double ease = 1 - Math.pow(1 - t, 3);
        card.model.setAlpha(ease);
        card.model.setScale(.84 + .16 * ease + Math.sin(t * Math.PI) * .07);
        card.model.setPos(new V3(card.modelX, card.modelY + 14 * (1 - ease)));
        card.name.setAlpha(clamp((elapsed - 80) / 220));
        card.details.setAlpha(clamp((elapsed - 150) / 220));
        card.rays.setAlpha(ease * .18);
        card.rays.setRotation(new V3(0, 0, Math.max(0, elapsed) / 35));
        double burst = clamp((elapsed - 60) / 620);
        for (int i = 0; i < card.sparks.length; i++) {
            double angle = 2 * Math.PI * i / card.sparks.length;
            double radius = 18 + 52 * burst;
            card.sparks[i].setPos(new V3(card.centerX + Math.cos(angle) * radius,
                    65 + Math.sin(angle) * radius * .7 + burst * burst * 14));
            card.sparks[i].setAlpha(elapsed < 60 ? 0 : (1 - burst) * .85);
        }
        card.revealed = elapsed >= 700;
    }

    static void setWrappedName(Text text, String value, double width, double scale) {
        Text measure = new Text().setFont(text.getFont());
        String wrapped = wrapName(value, width, candidate -> {
            measure.setValue(candidate);
            return measure.getSizeX() * scale;
        });
        text.setAutoSkip(-1).setClientAutoSkip(-1)
                .setScale(scale).setLineHeight(20).setValue(wrapped);
    }

    static String wrapName(String value, double width, ToDoubleFunction<String> measure) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : value.trim().split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && measure.applyAsDouble(candidate) > width) {
                lines.add(line);
                line = "";
            }
            String remaining = word;
            while (measure.applyAsDouble(remaining) > width && remaining.length() > 1) {
                if (!line.isEmpty()) {
                    lines.add(line);
                    line = "";
                }
                int end = 1;
                while (end < remaining.length()
                        && measure.applyAsDouble(remaining.substring(0, end + 1)) <= width) {
                    end++;
                }
                lines.add(remaining.substring(0, end));
                remaining = remaining.substring(end);
            }
            line = line.isEmpty() ? remaining : line + " " + remaining;
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        if (lines.size() > 3) {
            String last = lines.get(2);
            while (!last.isEmpty() && measure.applyAsDouble(last + "…") > width) {
                last = last.substring(0, last.length() - 1);
            }
            lines = new ArrayList<>(lines.subList(0, 3));
            lines.set(2, last + "…");
        }
        return String.join("\n", lines);
    }

    static void fit(Text text, double width, double scale) {
        text.setScale(1);
        text.setScale(Math.min(scale, width / Math.max(1, text.getSizeX())));
    }

    private static Text centered(String value, double x, double y, double scale) {
        return new Text(value).setPos(new V3(x, y)).setScale(scale)
                .setOrigin(Relative.TOP).setInteractive(false);
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static final class Card {
        private final AbstractElement<?> root;
        private final CompoundDisplay model;
        private final Text check;
        private final int slot;
        private Image rays;
        private Text name;
        private Container details;
        private Rectangle[] sparks;
        private long delay;
        private double modelX, modelY, centerX;
        private boolean revealed;

        private Card(AbstractElement<?> root, CompoundDisplay model, Text check, int slot) {
            this.root = root;
            this.model = model;
            this.check = check;
            this.slot = slot;
        }
    }
}

package dev.jhonnik.newyear.toy.machine;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.ToDoubleFunction;

final class ToyMachineScene extends Container {

    static final int COLUMNS = 5;
    static final double ROW_HEIGHT = 288;
    static final double TOP = 28;
    static final double BOTTOM = 40;
    private static final double GAP = 12;
    private final List<Card> cards = new ArrayList<>();
    private long startedAt;

    ToyMachineScene(double width) {
        setSize(new V3(width, 356));
    }

    void showResults(List<Toy> toys, Set<String> bannedNames) {
        reset();
        clearChildren();
        cards.clear();
        int columns = Math.max(1, Math.min(COLUMNS, toys.size()));
        int rows = (toys.size() + columns - 1) / columns;
        double width = (getSizeX() - (columns - 1) * GAP) / columns;
        setSizeY(TOP + rows * ROW_HEIGHT + (rows - 1) * GAP + BOTTOM);

        for (int i = 0; i < toys.size(); i++) {
            Toy toy = toys.get(i);
            Container column = new Container()
                    .setSize(new V3(width, ROW_HEIGHT))
                    .setPos(new V3(i % columns * (width + GAP),
                            TOP + i / columns * (ROW_HEIGHT + GAP)));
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
                    centered(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, toy.getRarity().getTextColor(), toy.getRarity().getDisplayName()), width / 2, 0, .95),
                    centered(SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_SCENE_WEIGHT, String.format(Locale.US, "%.2f", toy.getWeight())),
                            width / 2, 28, .9),
                    centered(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, toy.getCondition().getColor(), toy.getCondition().getDisplayName()), width / 2, 56, .85)
            );
            Card card = new Card(model);
            card.rays = rays;
            card.name = name;
            card.details = details;
            card.delay = Math.min(i * 90L, 1500L);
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
            if (bannedNames.contains(toy.getName())) {
                card.ban = new Image(SimulatorTexture.BAN)
                        .setSize(new V3(96, 96))
                        .setOrigin(Relative.CENTER)
                        .setPos(new V3(width / 2, 62))
                        .setInteractive(false);
                column.addChild(card.ban);
            }
            cards.add(card);
            addChild(column);
            NewYearTooltips.item(model, () -> toy);
            reveal(card, -1);
        }
        startedAt = System.nanoTime();
    }

    void tick() {
        double elapsed = (System.nanoTime() - startedAt) / 1_000_000.0;
        for (Card card : cards) {
            if (!card.revealed) {
                reveal(card, elapsed - card.delay);
            }
        }
    }

    void reset() {
        for (Card card : cards) {
            card.model.setScale(1);
        }
    }

    private static void reveal(Card card, double elapsed) {
        double t = clamp(elapsed / 420);
        double ease = 1 - Math.pow(1 - t, 3);
        card.model.setAlpha(ease);
        if (card.ban != null) {
            card.ban.setAlpha(ease);
        }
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
        String localized = value == null ? "" : TextUtil.getLocalizedText(value);
        String wrapped = wrapName(localized, width, candidate -> {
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
        private final CompoundDisplay model;
        private Image rays;
        private Image ban;
        private Text name;
        private Container details;
        private Rectangle[] sparks;
        private long delay;
        private double modelX, modelY, centerX;
        private boolean revealed;

        private Card(CompoundDisplay model) {
            this.model = model;
        }
    }
}

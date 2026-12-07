package dev.jhonnik.newyear.santa.roll;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;

import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.sound.SoundCategory;
import dev.xdark.clientapi.sound.SoundRequest;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.HorizontalScrollView;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The roll of one gift: a card with the name of the gift on top and a reel of its rewards under it. Every reward is
 * marked with the color of how rare it is, the reel fades toward its ends and stops under the arrows. Then the won
 * reward stays lit, the others step back and the name of the gift gives way to what was won.
 */
public final class SantaRollHud extends VerticalLayout {

    static final double WIDTH = 660;
    private static final double INSET = 10;
    private static final double SPACING = 6;
    private static final double CONTENT_WIDTH = WIDTH - INSET * 2;
    private static final double HEADER_HEIGHT = 18;
    private static final double CARD_HEIGHT = 92;
    private static final double ARROW_SPACE = 8;
    private static final double STAGE_HEIGHT = CARD_HEIGHT + ARROW_SPACE * 2;
    static final double HEIGHT = INSET * 2 + HEADER_HEIGHT + SPACING + STAGE_HEIGHT;
    private static final String RESULT_SOUND = NewYearSound.GIFT_ROLL_REWARD;
    private static String spinSoundSource;
    private static boolean spinSoundPaused;
    private static int spinningRolls;
    private boolean spinSoundActive;
    private static long lastResultSoundAt;
    private final Text header = new Text()
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false);
    private final Container stage = new Container().setSize(new V3(CONTENT_WIDTH, STAGE_HEIGHT));
    private final RollElement roll = new RollElement();
    private SantaRollEntry winner;
    private double winnerChance;
    private boolean resultShown;

    public SantaRollHud() {
        setInset(INSET);
        setSpacing(SPACING);
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setOriginAndAlign(Relative.TOP);
        setEnabled(false);

        Container headerRow = new Container()
                .setSize(new V3(CONTENT_WIDTH, HEADER_HEIGHT))
                .addChild(header);
        roll.setPos(new V3(0, ARROW_SPACE));

        Container arrows = new Container()
                .setSize(new V3(CONTENT_WIDTH, STAGE_HEIGHT))
                .setInteractive(false);
        for (int row = 0; row < 4; row++) {
            double arrowWidth = 14 - row * 4;
            double x = (CONTENT_WIDTH - arrowWidth) / 2;
            arrows.addChild(arrowLine(arrowWidth, x, row * 2), arrowLine(arrowWidth, x, STAGE_HEIGHT - 2 - row * 2));
        }

        stage.addChild(roll, arrows);
        addChild(headerRow, stage);
    }

    private static Rectangle arrowLine(double width, double x, double y) {
        return new Rectangle()
                .setSize(new V3(width, 2))
                .setPos(new V3(x, y))
                .setColor(AbstractMenu.ACCENT_HOVER)
                .setInteractive(false);
    }

    /**
     * The color of a reward that drops with this chance, in percent.
     */
    private static Color rarity(double chance) {
        if (chance <= 2) {
            return AbstractMenu.RARITY_MYTHIC;
        }
        if (chance <= 8) {
            return AbstractMenu.RARITY_LEGENDARY;
        }
        if (chance <= 20) {
            return AbstractMenu.RARITY_EPIC;
        }
        return chance <= 45 ? AbstractMenu.RARITY_RARE : AbstractMenu.TEXT_MUTED;
    }

    private static String percent(double chance) {
        return String.format(Locale.ROOT, chance == Math.rint(chance) ? "%.0f%%" : "%.1f%%", chance);
    }

    /**
     * A line that does not fit is cut short: the text of the game is measured in its own pixels, two units each.
     */
    private static void setLine(Text text, String value, double room) {
        text.setValue(TextUtil.truncateMessage(value, (int) (room / 2), true));
    }

    private static SantaRollEntry findWinner(List<SantaRollEntry> entries, String winnerId) {
        for (SantaRollEntry entry : entries) {
            if (entry.getId().equals(winnerId)) {
                return entry;
            }
        }
        throw new IllegalArgumentException("Unknown Santa roll winner: " + winnerId);
    }

    private static String resultText(SantaRollEntry entry) {
        SantaRollEntry.Part part = entry.getParts().get(0);
        String name = part.getName() == null ? TextUtil.getLocalizedText("i18n.simulator.rebirth.talent.reward_label") : TextUtil.getLocalizedText(part.getName()).replace('\n', ' ');
        StringBuilder text = new StringBuilder(name);
        String quantity = part.getQuantity();

        if (quantity != null && !quantity.isEmpty()) {
            text.append(" x").append(TextUtil.getLocalizedText(quantity).replace('\n', ' '));
        }

        int additional = entry.getParts().size() - 1;
        if (additional > 0) {
            text.append(TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_HUD_MORE_SUFFIX, additional)));
        }

        return text.toString();
    }

    private void startSpinSound() {
        spinSoundActive = true;
        spinningRolls++;
        if (spinSoundSource == null) {
            spinSoundSource = SoundPlayer.play(SoundRequest.Builder.builder()
                    .location(ResourceLocation.of("http", NewYearSound.GIFT_ROLL_SPIN))
                    .category(SoundCategory.CUSTOM)
                    .volume(0.225f)
                    .pitch(1.0f)
                    .repeating(true)
                    .attenuationType(SoundRequest.AttenuationType.NONE)
                    .build());
            spinSoundPaused = false;
            updateSpinSound();
        }
    }

    static void updateSpinSound() {
        boolean paused = Enginex.getScreen() != null;
        if (spinSoundSource == null || spinSoundPaused == paused) {
            return;
        }
        spinSoundPaused = paused;
        if (paused) {
            SoundPlayer.pause(spinSoundSource);
        } else {
            Enginex.getClientApi().soundHandler().play(spinSoundSource);
        }
    }

    private void stopSpinSound() {
        if (!spinSoundActive) {
            return;
        }
        spinSoundActive = false;
        spinningRolls--;
        if (spinningRolls == 0 && spinSoundSource != null) {
            SoundPlayer.stop(spinSoundSource);
            spinSoundSource = null;
        }
    }

    private static void playResultSound() {
        if (Enginex.getScreen() != null) {
            return;
        }

        long now = System.nanoTime();

        if (lastResultSoundAt != 0 && now - lastResultSoundAt < 100_000_000L) {
            return;
        }

        lastResultSoundAt = now;

        SoundPlayer.play(RESULT_SOUND, 0.4f, 1.0f);
    }

    public void showRoll(SantaRollPayload payload, long durationMillis) {
        reset();
        winner = findWinner(payload.getEntries(), payload.getWinnerId());
        double totalWeight = 0;
        for (SantaRollEntry entry : payload.getEntries()) {
            totalWeight += entry.getWeight();
        }
        winnerChance = winner.getWeight() / totalWeight * 100;

        header.setColor(AbstractMenu.ACCENT_HOVER);
        setLine(header, TextUtil.getLocalizedText(payload.getTitle() == null
                ? NewYearI18n.SANTA_SANTA_ROLL_CONFIG_SANTA_GIFT : payload.getTitle()), CONTENT_WIDTH);

        roll.prepare(payload.getEntries(), winner);
        setEnabled(true);
        setAlpha(0);

        Animation.play(this, "santaRollAppear", 0.2, EasingFunc.EASE_OUT_CUBIC, (element, progress) -> setAlpha(progress));
        roll.play(durationMillis);
        startSpinSound();
    }

    public void showResult() {
        stopSpinSound();
        if (winner == null || resultShown) {
            return;
        }
        resultShown = true;
        roll.showWinner();

        header.setColor(rarity(winnerChance));
        setLine(header, resultText(winner), CONTENT_WIDTH);
        header.setAlpha(0);
        Animation.play(header, "santaResultAppear", 0.25, EasingFunc.EASE_OUT_CUBIC, (element, progress) -> header.setAlpha(progress));

        playResultSound();
    }

    public void showError(String message) {
        reset();
        stage.setEnabled(false);
        header.setColor(AbstractMenu.DANGER_HOVER);
        setLine(header, TextUtil.getLocalizedText(message), CONTENT_WIDTH);
        setEnabled(true);
    }

    public void reset() {
        stopSpinSound();
        Animation.stop(header, "santaResultAppear");
        header.setAlpha(1);
        Animation.stop(this, "santaRollAppear");
        roll.reset();

        winner = null;
        resultShown = false;

        setAlpha(1);
        setEnabled(false);
        stage.setEnabled(true);

        header.setValue("");
    }

    private static final class RollElement extends HorizontalScrollView<HorizontalLayout> {
        private static final String ANIMATION = "santaRoll";
        private static final int SLOT_COUNT = 50;
        private static final int WINNER_INDEX = 40;
        private static final double VIEW_WIDTH = CONTENT_WIDTH;
        private static final double HEIGHT = CARD_HEIGHT;
        private static final double SLOT_WIDTH = 100;
        private static final double SPACING = 6;
        /**
         * How much of the alpha a reward loses on the way from the middle to an end of the reel.
         */
        private static final double EDGE_FADE = 0.75;
        private static final double PASSED_ALPHA = 0.35;
        private static final double STEP = SLOT_WIDTH + SPACING;

        private final List<SlotElement> slots = new ArrayList<>();
        private SlotElement winner;
        private int focusedIndex = -1;
        private double targetOffset;
        private double maximumOffset;

        private RollElement() {
            super(HorizontalLayout.class);
            layout.setSpacing(SPACING);
            bar.setEnabled(false);
            setSize(new V3(VIEW_WIDTH, HEIGHT));
            clearEventListeners(MouseWheelEvent.class);
        }

        private void prepare(List<SantaRollEntry> entries, SantaRollEntry winnerEntry) {
            reset();
            double totalWeight = 0;
            for (SantaRollEntry entry : entries) {
                totalWeight += entry.getWeight();
            }

            WeightedRandomPicker<SantaRollEntry> picker = new WeightedRandomPicker<>(entries, SantaRollEntry::getWeight);

            for (int i = 0; i < SLOT_COUNT; i++) {
                SantaRollEntry entry = i == WINNER_INDEX ? winnerEntry : picker.pick();
                SlotElement slot = new SlotElement(entry, entry.getWeight() / totalWeight * 100);

                if (i == WINNER_INDEX) {
                    winner = slot;
                }

                slots.add(slot);
                layout.addChild(slot);
            }

            double contentWidth = SLOT_COUNT * SLOT_WIDTH + (SLOT_COUNT - 1) * SPACING;
            maximumOffset = contentWidth - VIEW_WIDTH;
            targetOffset = WINNER_INDEX * STEP + SLOT_WIDTH / 2 - VIEW_WIDTH / 2;
            setOffset(0);
        }

        private void play(long durationMillis) {
            Animation.play(this, ANIMATION, Math.max(1, durationMillis) / 1000.0, EasingFunc.EASE_OUT_QUINT, (element, progress) -> setOffset(targetOffset * progress));
        }

        private void setOffset(double updated) {
            updated = Math.max(0, Math.min(maximumOffset, Math.rint(updated)));

            setScrollProgress(maximumOffset > 0 ? updated / maximumOffset : 0);
            for (int i = 0; i < slots.size(); i++) {
                double middle = i * STEP + SLOT_WIDTH / 2 - updated;
                double away = Math.min(1, Math.abs(middle - VIEW_WIDTH / 2) / (VIEW_WIDTH / 2));
                slots.get(i).setAlpha(1 - EDGE_FADE * away * away);
            }

            int nextFocus = (int) Math.round((updated + VIEW_WIDTH / 2 - SLOT_WIDTH / 2) / STEP);
            nextFocus = Math.max(0, Math.min(slots.size() - 1, nextFocus));

            if (nextFocus == focusedIndex || slots.isEmpty()) {
                return;
            }

            if (focusedIndex >= 0) {
                slots.get(focusedIndex).setFocused(false);
            }

            focusedIndex = nextFocus;
            slots.get(focusedIndex).setFocused(true);
        }

        private void showWinner() {
            Animation.stop(this, ANIMATION);
            setOffset(targetOffset);
            if (winner != null) {
                for (SlotElement slot : slots) {
                    slot.setAlpha(slot == winner ? 1 : PASSED_ALPHA);
                }
                winner.showEffect();
            }
        }

        private void reset() {
            Animation.stop(this, ANIMATION);
            for (SlotElement slot : slots) {
                slot.stopEffect();
            }

            slots.clear();
            layout.clearChildren();
            winner = null;
            focusedIndex = -1;
            targetOffset = 0;
            maximumOffset = 0;
            setScrollProgress(0);
        }
    }

    private static final class SlotElement extends CarvedRectangle {
        private static final String EFFECT = "santaRewardEffect";
        private static final int SHOWN_PARTS = 3;
        private static final double ICON_SIZE = 40;
        private static final double ICON_SPACING = 2;
        private static final double ICONS_Y = 6;
        private static final double ICONS_MIDDLE = ICONS_Y + ICON_SIZE / 2;
        private static final double QUANTITY_Y = 50;
        private static final double TEXT_ROOM = RollElement.SLOT_WIDTH - 8;
        private static final double CHANCE_Y = -6;
        private static final int SPARKS = 10;
        private final HorizontalLayout icons = new HorizontalLayout()
                .setSpacing(ICON_SPACING)
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, ICONS_Y));
        private final CarvedRectangle flash = new CarvedRectangle()
                .setSize(new V3(RollElement.SLOT_WIDTH, CARD_HEIGHT))
                .setCarveSize(2)
                .setInteractive(false)
                .setEnabled(false);
        private final List<Rectangle> sparks = new ArrayList<>();
        private final Color rarity;

        private SlotElement(SantaRollEntry entry, double chance) {
            this.rarity = rarity(chance);
            setSize(new V3(RollElement.SLOT_WIDTH, RollElement.HEIGHT));
            setCarveSize(2);
            setInteractive(false);
            setFocused(false);
            flash.setColor(AbstractMenu.OUTLINE_SUBTLE);
            addChild(flash, icons);

            int visibleParts = Math.min(SHOWN_PARTS, entry.getParts().size());
            double iconSize = Math.min(ICON_SIZE,
                    Math.floor((TEXT_ROOM - (visibleParts - 1) * ICON_SPACING) / visibleParts / 2) * 2);

            for (int i = 0; i < visibleParts; i++) {
                SantaRollEntry.Part part = entry.getParts().get(i);
                Container item = new Container().setSize(new V3(iconSize, ICON_SIZE)).setInteractive(false);

                if (part.getDisplay() != null) {
                    item.addChild(new CompoundDisplay().setSize(new V3(iconSize, iconSize)).setOriginAndAlign(Relative.CENTER).setInteractive(false).apply(part.getDisplay()));
                } else {
                    item.addChild(new Text("?").setColor(AbstractMenu.TEXT_PRIMARY).setOriginAndAlign(Relative.CENTER).setInteractive(false));
                }

                icons.addChild(item);
            }

            String quantityText = "";
            if (entry.getParts().size() == 1) {
                String quantity = entry.getParts().get(0).getQuantity();
                if (quantity != null && !quantity.isEmpty()) {
                    quantityText = "x" + TextUtil.getLocalizedText(quantity).replace('\n', ' ');
                }
            } else {
                quantityText = TextUtil.getLocalizedText(
                        SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_HUD_REWARDS, entry.getParts().size()));
            }

            Text quantity = new Text()
                    .setColor(AbstractMenu.TEXT_PRIMARY)
                    .setOriginAndAlign(Relative.TOP)
                    .setPos(new V3(0, QUANTITY_Y))
                    .setInteractive(false);
            setLine(quantity, quantityText, TEXT_ROOM);

            Text chanceText = new Text(percent(chance))
                    .setColor(rarity)
                    .setOriginAndAlign(Relative.BOTTOM)
                    .setPos(new V3(0, CHANCE_Y))
                    .setInteractive(false);
            addChild(quantity, chanceText);

            List<String> lines = new ArrayList<>();
            for (SantaRollEntry.Part part : entry.getParts()) {
                String name = TextUtil.getLocalizedText(part.getName() == null
                        ? "i18n.simulator.rebirth.talent.reward_label" : part.getName());
                String quantityValue = part.getQuantity();
                lines.add("§f" + name + (quantityValue == null || quantityValue.isEmpty()
                        ? "" : " §bx" + TextUtil.getLocalizedText(quantityValue)));
            }

            lines.add("");
            lines.add(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_HUD_CHANCE, String.format(Locale.ROOT, "%.1f", chance)));
            Tooltip.add(this, () -> Tooltip.update(NewYearI18n.SANTA_SANTA_ROLL_HUD_GIFT_CONTENTS, lines, ""));
            setInteractive(false);
        }

        private void ensureSparks() {
            if (!sparks.isEmpty()) {
                return;
            }

            for (int i = 0; i < SPARKS; i++) {
                Rectangle spark = new Rectangle()
                        .setSize(new V3(4, 4))
                        .setOrigin(Relative.CENTER)
                        .setColor(i % 2 == 0 ? AbstractMenu.TEXT_PRIMARY : rarity)
                        .setInteractive(false)
                        .setEnabled(false);

                sparks.add(spark);
                addChild(spark);
            }
        }

        private void setFocused(boolean focused) {
            setColor(focused ? AbstractMenu.SURFACE_RAISED : AbstractMenu.SURFACE_DIVIDER);
            setOutlineColor(focused ? rarity : AbstractMenu.OUTLINE_MUTED);
        }

        private void showEffect() {
            stopEffect();
            ensureSparks();
            setInteractive(true);
            setColor(AbstractMenu.SURFACE_RAISED);
            setOutlineColor(rarity);

            flash.setEnabled(true);
            flash.setAlpha(0);

            for (Rectangle spark : sparks) {
                spark.setEnabled(true);
                spark.setAlpha(0);
                spark.setPos(new V3(RollElement.SLOT_WIDTH / 2, ICONS_MIDDLE));
            }

            Animation.play(this, EFFECT, 0.7, EasingFunc.EASE_OUT_CUBIC, (element, progress) -> {
                double pulse = Math.sin(Math.PI * progress);
                icons.setScale(1 + pulse * 0.12);
                flash.setAlpha(pulse);

                for (int i = 0; i < sparks.size(); i++) {
                    double direction = Math.PI * 2 * i / sparks.size();
                    double distance = 12 + 32 * progress;
                    Rectangle spark = sparks.get(i);

                    spark.setPos(new V3(
                            Math.rint(RollElement.SLOT_WIDTH / 2 + Math.cos(direction) * distance),
                            Math.rint(ICONS_MIDDLE + Math.sin(direction) * distance)
                    ));
                    spark.setAlpha(pulse);

                    if (progress >= 1) {
                        spark.setEnabled(false);
                    }
                }

                if (progress >= 1) {
                    flash.setEnabled(false);
                    icons.setScale(1);
                }
            });
        }

        private void stopEffect() {
            Animation.stop(this, EFFECT);
            icons.setScale(1);
            flash.setEnabled(false);
            setInteractive(false);

            for (Rectangle spark : sparks) {
                spark.setEnabled(false);
            }
        }
    }
}

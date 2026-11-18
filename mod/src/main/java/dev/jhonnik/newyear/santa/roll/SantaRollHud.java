package dev.jhonnik.newyear.santa.roll;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;

import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.sound.SoundCategory;
import dev.xdark.clientapi.sound.SoundRequest;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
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

public final class SantaRollHud extends VerticalLayout {
    private static final double WIDTH = 660;
    private static final double CARD_HEIGHT = 76;
    private static final double STAGE_HEIGHT = CARD_HEIGHT + 24;
    private static final String RESULT_SOUND = NewYearSound.GIFT_ROLL_REWARD;
    private static String spinSoundSource;
    private static boolean spinSoundPaused;
    private static int spinningRolls;
    private boolean spinSoundActive;
    private static long lastResultSoundAt;
    private final Container stage = new Container().setSize(new V3(WIDTH, STAGE_HEIGHT));
    private final RollElement roll = new RollElement();
    private final Text result = new Text().setScale(0.85).setOriginAndAlign(Relative.TOP).setInteractive(false);
    private SantaRollEntry winner;
    private boolean resultShown;

    public SantaRollHud() {
        setSpacing(2);
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenDebugInfoOpen(true);
        setSkipRenderWhenPlayerListOpen(true);
        setEnabled(false);

        CarvedRectangle background = new CarvedRectangle().setSize(new V3(WIDTH, CARD_HEIGHT + 8))
                .setPos(new V3(0, 8))
                .setCarveSize(2)
                .setColor(new Color(15, 24, 37, 0.92))
                .setOutlineColor(NewYearMenuTheme.SANTA_BORDER)
                .setInteractive(false);
        roll.setPos(new V3(10, 12));

        Container marker = new Container()
                .setSize(new V3(WIDTH, STAGE_HEIGHT))
                .setInteractive(false);

        marker.addChild(new Rectangle()
                .setSize(new V3(2, CARD_HEIGHT + 8))
                .setPos(new V3(WIDTH / 2 - 1, 8))
                .setColor(Palette.CYAN_LIGHT)
                .setInteractive(false));

        for (int row = 0; row < 4; row++) {
            double markerWidth = 14 - row * 4;
            double x = (WIDTH - markerWidth) / 2;

            marker.addChild(new Rectangle()
                    .setSize(new V3(markerWidth, 2))
                    .setPos(new V3(x, row * 2))
                    .setColor(Palette.WHITE)
                    .setInteractive(false));

            marker.addChild(new Rectangle()
                    .setSize(new V3(markerWidth, 2))
                    .setPos(new V3(x, STAGE_HEIGHT - 2 - row * 2))
                    .setColor(Palette.WHITE)
                    .setInteractive(false));
        }

        stage.addChild(background, roll, marker);
        addChild(stage, result);
    }

    private static void fitSingleLine(Text text, double maximumWidth, double preferredScale) {
        text.setAutoSkip(-1);
        text.setClientAutoSkip(-1);
        double width = text.getSizeX();
        text.setScale(width > 0 ? Math.min(preferredScale, maximumWidth / width) : preferredScale);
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
        StringBuilder text = new StringBuilder("§f").append(name);
        String quantity = part.getQuantity();

        if (quantity != null && !quantity.isEmpty()) {
            text.append(" §b×").append(TextUtil.getLocalizedText(quantity).replace('\n', ' '));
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

        result.setValue(resultText(winner));
        fitSingleLine(result, WIDTH - 32, 0.85);

        result.setEnabled(true);
        result.setAlpha(0);

        Animation.play(result, "santaResultAppear", 0.25, EasingFunc.EASE_OUT_CUBIC, (element, progress) -> result.setAlpha(progress));

        playResultSound();
    }

    public void showError(String message) {
        reset();
        stage.setEnabled(false);
        result.setValue("§c" + TextUtil.getLocalizedText(message));
        result.setEnabled(true);
        setEnabled(true);
    }

    public void reset() {
        stopSpinSound();
        Animation.stop(result, "santaResultAppear");
        result.setAlpha(1);
        Animation.stop(this, "santaRollAppear");
        roll.reset();

        winner = null;
        resultShown = false;

        setAlpha(1);
        setEnabled(false);
        stage.setEnabled(true);

        result.setValue("");
        result.setEnabled(false);
    }

    private static final class RollElement extends HorizontalScrollView<HorizontalLayout> {
        private static final String ANIMATION = "santaRoll";
        private static final int SLOT_COUNT = 50;
        private static final int WINNER_INDEX = 40;
        private static final double VIEW_WIDTH = 640;
        private static final double HEIGHT = CARD_HEIGHT;
        private static final double SLOT_WIDTH = 80;
        private static final double SPACING = 8;
        private static final double STEP = SLOT_WIDTH + SPACING;

        private final List<SlotElement> slots = new ArrayList<>();
        private SlotElement winner;
        private int focusedIndex = -1;
        private double targetOffset;
        private double currentOffset;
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

            currentOffset = updated;
            setScrollProgress(maximumOffset > 0 ? updated / maximumOffset : 0);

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
            currentOffset = 0;
            maximumOffset = 0;
            setScrollProgress(0);
        }
    }

    private static final class SlotElement extends CarvedRectangle {
        private static final String EFFECT = "santaRewardEffect";
        private final HorizontalLayout icons = new HorizontalLayout()
                .setSpacing(2)
                .setOriginAndAlign(Relative.CENTER)
                .setPos(new V3(0, -15));
        private final Rectangle flash = new Rectangle().setSize(new V3(76, 84))
                .setSize(new V3(76, CARD_HEIGHT - 4))
                .setColor(Palette.WHITE)
                .setInteractive(false)
                .setEnabled(false);
        private final List<Rectangle> sparks = new ArrayList<>();

        private SlotElement(SantaRollEntry entry, double chance) {
            setSize(new V3(RollElement.SLOT_WIDTH, RollElement.HEIGHT));
            setCarveSize(2);
            setInteractive(false);
            setFocused(false);
            addChild(flash, icons);

            int visibleParts = Math.min(3, entry.getParts().size());
            double iconSize = Math.min(36, Math.floor((68.0 - (visibleParts - 1) * 2) / visibleParts));

            for (int i = 0; i < visibleParts; i++) {
                SantaRollEntry.Part part = entry.getParts().get(i);
                Container item = new Container().setSize(new V3(iconSize, 50)).setInteractive(false);

                if (part.getDisplay() != null) {
                    item.addChild(new CompoundDisplay().setSize(new V3(iconSize, iconSize)).setOriginAndAlign(Relative.CENTER).setInteractive(false).apply(part.getDisplay()));
                } else {
                    item.addChild(new Text("?").setScale(1).setColor(Palette.WHITE_86).setOriginAndAlign(Relative.CENTER).setInteractive(false));
                }

                icons.addChild(item);
            }

            String quantityText = "";
            if (entry.getParts().size() == 1) {
                String quantity = entry.getParts().get(0).getQuantity();
                if (quantity != null && !quantity.isEmpty()) {
                    quantityText = "×" + TextUtil.getLocalizedText(quantity).replace('\n', ' ');
                }
            } else {
                quantityText = SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_HUD_REWARDS, entry.getParts().size());
            }

            Text quantity = new Text(quantityText)
                    .setColor(Palette.WHITE)
                    .setOriginAndAlign(Relative.TOP)
                    .setPos(new V3(0, CARD_HEIGHT - 32))
                    .setInteractive(false);
            fitSingleLine(quantity, 68, 0.62);
            addChild(quantity);

            String chanceText = String.format(Locale.ROOT, chance == Math.rint(chance) ? "%.0f%%" : "%.1f%%", chance);
            CarvedRectangle chanceBadge = new CarvedRectangle().setSize(new V3(70, 16)).setCarveSize(2).setOriginAndAlign(Relative.BOTTOM).setPos(new V3(0, -4)).setColor(NewYearMenuTheme.SANTA_CHANCE_PANEL).setOutlineColor(NewYearMenuTheme.SANTA_CHANCE_BORDER).setInteractive(false);
            chanceBadge.addChild(new Text(chanceText).setScale(0.52).setColor(Palette.WHITE_86).setOriginAndAlign(Relative.CENTER).setInteractive(false));
            addChild(chanceBadge);

            if (entry.getParts().size() > visibleParts) {
                addChild(new Text("+" + (entry.getParts().size() - visibleParts)).setScale(0.6).setOriginAndAlign(Relative.TOP_RIGHT).setPos(new V3(-5, 5)).setInteractive(false));
            }

            List<String> lines = new ArrayList<>();
            for (SantaRollEntry.Part part : entry.getParts()) {
                String name = TextUtil.getLocalizedText(part.getName() == null
                        ? "i18n.simulator.rebirth.talent.reward_label" : part.getName());
                String quantityValue = part.getQuantity();
                lines.add("§f" + name + (quantityValue == null || quantityValue.isEmpty()
                        ? "" : " §b×" + TextUtil.getLocalizedText(quantityValue)));
            }

            lines.add("");
            lines.add(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_HUD_CHANCE, String.format(Locale.ROOT, "%.1f", chance)));
            NewYearTooltips.content(this, NewYearI18n.SANTA_SANTA_ROLL_HUD_GIFT_CONTENTS, lines, NewYearTooltips.Style.CHRISTMAS_3);
            setInteractive(false);
        }

        private void ensureSparks() {
            if (!sparks.isEmpty()) {
                return;
            }

            for (int i = 0; i < 10; i++) {
                Rectangle spark = new Rectangle()
                        .setSize(new V3(2, 2))
                        .setOrigin(Relative.CENTER)
                        .setColor((i % 2 == 0 ? Palette.WHITE : Palette.CYAN_LIGHT))
                        .setInteractive(false)
                        .setEnabled(false);

                sparks.add(spark);
                addChild(spark);
            }
        }

        private void setFocused(boolean focused) {
            setColor(focused ? NewYearMenuTheme.SANTA_FOCUSED : NewYearMenuTheme.SANTA_NORMAL);
            setOutlineColor(focused ? NewYearMenuTheme.SANTA_FOCUSED_BORDER : NewYearMenuTheme.SANTA_NORMAL_BORDER);
        }

        private void showEffect() {
            stopEffect();
            ensureSparks();
            setInteractive(true);
            setColor(NewYearMenuTheme.SANTA_SELECTED);
            setOutlineColor(Palette.WHITE);

            flash.setEnabled(true);
            flash.setAlpha(0);

            for (Rectangle spark : sparks) {
                spark.setEnabled(true);
                spark.setAlpha(0);
                spark.setPos(new V3(40, CARD_HEIGHT / 2 - 15));
            }

            Animation.play(this, EFFECT, 0.7, EasingFunc.EASE_OUT_CUBIC, (element, progress) -> {
                double pulse = Math.sin(Math.PI * progress);
                icons.setScale(1 + pulse * 0.08);
                flash.setAlpha(pulse * 0.16);

                for (int i = 0; i < sparks.size(); i++) {
                    double direction = Math.PI * 2 * i / sparks.size();
                    double distance = 8 + 19 * progress;
                    Rectangle spark = sparks.get(i);

                    spark.setPos(new V3(
                            Math.rint(40 + Math.cos(direction) * distance),
                            Math.rint(CARD_HEIGHT / 2 - 15 + Math.sin(direction) * distance)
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

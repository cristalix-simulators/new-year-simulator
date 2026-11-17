package dev.jhonnik.newyear.gift.delivery;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightStatePayload;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.sleigh.SleighManager;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public final class GiftThrowHud extends Container implements Bean {
    private static final double WIDTH = 304;
    private static final double HEIGHT = 54;
    private static final double FEEDBACK_Y_WITH_GIFT = -138;
    private static final double FEEDBACK_Y_WITHOUT_GIFT = -72;

    private static final long FEEDBACK_DURATION = 2_200_000_000L;
    private static final Color SUCCESS = Palette.GREEN_LIGHT;
    private static final Color PERFECT = Palette.YELLOW_LIGHT;
    private static final Color ERROR = Palette.RED_LIGHT;

    private final GiftSelectionManager selectionManager;
    private final GiftThrowManager throwManager;
    private final GiftThrowTrajectory trajectory;

    private final Text giftText = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(0.85)
            .setPos(new V3(12, 10))
            .setColor(NewYearMenuTheme.TITLE)
            .setInteractive(false);
    private final Text comboText = new Text()
            .setScale(0.6)
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-12, 12))
            .setColor(PERFECT)
            .setInteractive(false);
    private final Text actionText = new Text()
            .setScale(0.68)
            .setPos(new V3(12, 36))
            .setColor(NewYearMenuTheme.MUTED)
            .setInteractive(false);
    private final Text chargeText = new Text()
            .setScale(0.65)
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-12, 36))
            .setColor(NewYearMenuTheme.TITLE)
            .setInteractive(false);
    private final Text releaseHint = new Text(NewYearI18n.GIFT_GIFT_THROW_HUD_RELEASE_RMB)
            .setScale(0.7)
            .setColor(Palette.WHITE)
            .setInteractive(false)
            .setEnabled(false);

    private final Rectangle chargeTrack = new Rectangle()
            .setSize(new V3(WIDTH - 24, 4))
            .setPos(new V3(12, 62))
            .setColor(NewYearMenuTheme.CARD)
            .setInteractive(false);
    private final Rectangle chargeFill = new Rectangle()
            .setSize(new V3(0, 4))
            .setPos(new V3(12, 62))
            .setColor(NewYearMenuTheme.TITLE)
            .setInteractive(false);

    private final CarvedRectangle feedback = new CarvedRectangle()
            .setSize(new V3(WIDTH, 54))
            .setOriginAndAlign(Relative.BOTTOM)
            .setPos(new V3(0, FEEDBACK_Y_WITHOUT_GIFT))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setInteractive(false).setEnabled(false);
    private final Rectangle feedbackAccent = new Rectangle()
            .setSize(new V3(2, 38))
            .setPos(new V3(6, 8))
            .setInteractive(false);
    private final Text feedbackTitle = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(0.85)
            .setPos(new V3(16, 8))
            .setInteractive(false);
    private final Text feedbackReward = new Text()
            .setScale(0.75)
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-12, 9))
            .setColor(SUCCESS)
            .setInteractive(false);
    private final Text feedbackDetails = new Text()
            .setScale(0.63)
            .setPos(new V3(16, 33))
            .setColor(NewYearMenuTheme.MUTED)
            .setInteractive(false);

    private double feedbackY = FEEDBACK_Y_WITHOUT_GIFT;
    private long feedbackPositionUpdatedAt;
    private long observedFeedbackVersion;
    private long feedbackStartedAt;
    private long feedbackEndsAt;
    private int combo;
    private double comboBonus;
    private String lastGiftName = "";

    public GiftThrowHud(
            GiftSelectionManager selectionManager,
            GiftThrowManager throwManager,
            GiftThrowTrajectory trajectory
    ) {
        this.selectionManager = selectionManager;
        this.throwManager = throwManager;
        this.trajectory = trajectory;

        setSize(new V3(WIDTH, HEIGHT));
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, -72));
        setInteractive(false);
        setEnabled(false);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);

        CarvedRectangle background = new CarvedRectangle()
                .setSize(new V3(WIDTH, HEIGHT))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setInteractive(false);

        giftText
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(0.8)
                .setPos(new V3(10, 9));

        comboText
                .setScale(0.65)
                .setPos(new V3(-10, 10));

        actionText
                .setScale(0.7)
                .setPos(new V3(10, 30));

        chargeText
                .setScale(0.65)
                .setPos(new V3(-10, 30));

        chargeTrack
                .setPos(new V3(10, 48))
                .setSize(new V3(WIDTH - 20, 2));

        chargeFill
                .setPos(new V3(10, 48))
                .setSize(new V3(0, 2));

        feedback
                .setSize(new V3(WIDTH, 44))
                .setScale(1.15)
                .setPos(new V3(0, FEEDBACK_Y_WITHOUT_GIFT))
                .setSkipRenderWhenPlayerListOpen(true)
                .setSkipRenderWhenDebugInfoOpen(true);

        feedbackAccent
                .setPos(new V3(6, 7))
                .setSize(new V3(2, 30));

        feedbackTitle
                .setPos(new V3(14, 7))
                .setScale(0.75);

        feedbackReward
                .setPos(new V3(-10, 8))
                .setScale(0.65);

        feedbackDetails
                .setPos(new V3(14, 27))
                .setScale(0.6);

        addChild(releaseHint);

        addChild(
                background,
                giftText,
                comboText,
                actionText,
                chargeText,
                chargeTrack,
                chargeFill
        );

        feedback.addChild(
                feedbackAccent,
                feedbackTitle,
                feedbackReward,
                feedbackDetails
        );

        registerEvent(PreTransformEvent.class, event -> updateCharge());
        feedback.registerEvent(
                PreTransformEvent.class,
                event -> updateFeedbackAnimation()
        );
    }

    @Override
    public void init() {
        Overlay.add(this);
        Overlay.add(feedback);

        Enginex.registerEvent(GameTickPre.class, event -> update());

        MessageService.registerListener(
                DayNightStatePayload.class,
                DayNightStatePayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    if (payload != null && payload.getPhase() == DayNightPhase.DAY) {
                        combo = 0;
                        comboBonus = 0;
                    }
        })
        );
    }

    private void update() {
        if (SleighManager.isFlying()) {
            clearState();
            return;
        }
        if (Enginex.getMinecraft().getPlayer() == null) {
            clearState();
            return;
        }

        long version = throwManager.getFeedbackVersion();

        if (version != observedFeedbackVersion) {
            observedFeedbackVersion = version;
            showFeedback();
        }

        Gift selected = selectionManager.getSelectedGift();

        if (selected != null) {
            lastGiftName = plain(selected.getDisplayName());
        }

        boolean screenClear = Enginex.getScreen() == null;
        boolean busy = throwManager.isBusy();

        setEnabled(screenClear && (selected != null || busy));

        comboText.setEnabled(combo > 0);
        fit(
                comboText,
                "×" + combo + "  +" + Math.round(comboBonus * 100) + "%",
                92
        );

        fit(
                giftText,
                lastGiftName.isEmpty() ? NewYearI18n.GIFT_GIFT_THROW_HUD_GIFT : lastGiftName,
                combo > 0 ? WIDTH - 122 : WIDTH - 20
        );

        updateCharge();

        feedback.setEnabled(screenClear && System.nanoTime() < feedbackEndsAt);

        updateFeedbackAnimation();
    }

    private void updateCharge() {
        boolean charging = throwManager.isCharging();

        chargeTrack.setEnabled(charging);
        chargeFill.setEnabled(charging);
        chargeText.setEnabled(charging);
        releaseHint.setEnabled(false);

        if (!charging) {
            actionText.setColor(NewYearMenuTheme.MUTED);

            fit(
                    actionText,
                    throwManager.isBusy() ? throwManager.getStatusText() : NewYearI18n.GIFT_GIFT_THROW_HUD_HOLD_RMB_TO_THROW,
                    WIDTH - 20
            );

            return;
        }

        double progress = Math.max(0, Math.min(1, throwManager.getChargeProgress()));

        GiftThrowTrajectory.AimState state = trajectory.getAimState();

        Color color;
        String text;

        switch (state) {
            case PERFECT:
                color = PERFECT;
                text = NewYearI18n.GIFT_GIFT_THROW_HUD_PERFECT_EXCLAIM;
                break;

            case HIT:
                color = SUCCESS;
                text = NewYearI18n.GIFT_GIFT_THROW_HUD_HIT_EXCLAIM;
                break;

            case BLOCKED:
                color = ERROR;
                text = NewYearI18n.GIFT_GIFT_THROW_HUD_OBSTACLE;
                break;

            case MISS:
                color = NewYearMenuTheme.MUTED;
                text = NewYearI18n.GIFT_GIFT_THROW_HUD_AIM_AT_CHIMNEY;
                break;

            default:
                color = NewYearMenuTheme.MUTED;
                text = NewYearI18n.GIFT_GIFT_THROW_HUD_PREPARING;
                break;
        }

        actionText.setColor(color);

        boolean willHit = state == GiftThrowTrajectory.AimState.PERFECT || state == GiftThrowTrajectory.AimState.HIT;

        if (willHit) {
            double availableWidth = WIDTH - 60;
            double hintWidth = releaseHint.getScaledSizeX();
            double gap = 8;

            fit(actionText, text, availableWidth - hintWidth - gap);

            releaseHint.setPos(new V3(
                    actionText.getPos().getX() + actionText.getScaledSizeX() + gap,
                    actionText.getPos().getY()
            ));

            releaseHint.setEnabled(true);
        } else {
            fit(actionText, text, WIDTH - 60);
        }

        chargeFill.setSize(new V3(Math.rint((WIDTH - 20) * progress), 2));

        chargeFill.setColor(
                state == GiftThrowTrajectory.AimState.HIT
                        || state == GiftThrowTrajectory.AimState.PERFECT
                        || state == GiftThrowTrajectory.AimState.BLOCKED
                        ? color
                        : NewYearMenuTheme.TITLE
        );

        chargeText.setColor(NewYearMenuTheme.TITLE);
        chargeText.setValue(Math.round(progress * 100) + "%");
    }

    private void showFeedback() {
        GiftThrowResultPayload result = throwManager.getLastResult();

        if (result == null) {
            String error = plain(throwManager.getLastError());
            if (!error.isEmpty()) {
                showNotice(NewYearI18n.GIFT_GIFT_THROW_HUD_THROW_FAILED, error, "", ERROR);
            }
            return;
        }

        combo = result.getCombo();
        comboBonus = result.getComboBonus();

        String reward = plain(result.getReward());
        if (!reward.isEmpty() && !reward.startsWith("+")) {
            reward = "+" + reward;
        }

        if (result.getResult() == null) {
            return;
        }

        switch (result.getResult()) {
            case PERFECT:
                showNotice(
                        NewYearI18n.GIFT_GIFT_THROW_HUD_PERFECT,
                        combo > 0
                                ? SimulatorI18n.of(NewYearI18n.GIFT_GIFT_THROW_HUD_STREAK_BONUS, combo, Math.round(comboBonus*100))
                                : NewYearI18n.GIFT_GIFT_THROW_HUD_PRECISE_HIT,
                        reward,
                        PERFECT
                );
                break;
            case HIT:
                showNotice(NewYearI18n.GIFT_GIFT_THROW_HUD_DELIVERED, NewYearI18n.GIFT_GIFT_THROW_HUD_GIFT_IN_CHIMNEY, reward, SUCCESS);
                break;
            case MISS:
                showNotice(NewYearI18n.GIFT_GIFT_THROW_HUD_MISS, NewYearI18n.GIFT_GIFT_THROW_HUD_GIFT_KEPT, "", NewYearMenuTheme.MUTED);
                break;
            case CANCELLED:
                break;
        }
    }

    private void showNotice(String title, String details, String reward, Color accent) {
        feedbackAccent.setColor(accent);
        feedbackTitle.setColor(accent);

        boolean hasReward = reward != null && !reward.isEmpty();

        fit(feedbackReward, reward, 104);
        feedbackReward.setEnabled(hasReward);

        fit(feedbackTitle, title, hasReward ? WIDTH - 132 : WIDTH - 24);
        fit(feedbackDetails, details, WIDTH - 24);

        feedbackStartedAt = System.nanoTime();
        feedbackEndsAt = feedbackStartedAt + FEEDBACK_DURATION;
        feedback.setAlpha(0);
    }

    private void updateFeedbackAnimation() {
        if (feedbackEndsAt == 0) {
            return;
        }

        long now = System.nanoTime();

        if (now >= feedbackEndsAt) {
            feedback.setEnabled(false);
            feedbackPositionUpdatedAt = 0;
            return;
        }

        double targetY = isEnabled() ? FEEDBACK_Y_WITH_GIFT : FEEDBACK_Y_WITHOUT_GIFT;

        if (feedbackPositionUpdatedAt == 0) {
            feedbackY = targetY;
        } else {
            double delta = Math.min(0.1, Math.max(0, (now - feedbackPositionUpdatedAt) / 1_000_000_000.0));

            double smoothing = 1 - Math.exp(-delta * 14);
            feedbackY += (targetY - feedbackY) * smoothing;

            if (Math.abs(targetY - feedbackY) < 0.1) {
                feedbackY = targetY;
            }
        }

        feedbackPositionUpdatedAt = now;

        double appear = Math.min(1, (now - feedbackStartedAt) / 120_000_000.0);

        double disappear = Math.min(1, (feedbackEndsAt - now) / 250_000_000.0);

        feedback.setAlpha(Math.max(0, Math.min(appear, disappear)));

        double eased = 1 - Math.pow(1 - appear, 3);

        feedback.setPos(new V3(0, feedbackY + (1 - eased) * 3));
    }

    private static String plain(String value) {
        return value == null ? "" : TextUtil.getLocalizedText(value).replaceAll("(?i)§[0-9a-fk-or]", "").replaceAll("(?i)¨[0-9a-f]{6}", "").replaceAll("[\\r\\n]+", " ").trim();
    }

    private static void fit(Text text, String value, double width) {
        text.setAutoSkip(-1);
        text.setClientAutoSkip(-1);

        String shortened = plain(value);
        text.setValue(shortened);

        if (text.getScaledSizeX() <= width) {
            return;
        }

        while (!shortened.isEmpty()) {
            shortened = shortened.substring(0, shortened.offsetByCodePoints(shortened.length(), -1));
            text.setValue(shortened + "...");

            if (text.getScaledSizeX() <= width) {
                return;
            }
        }

        text.setValue("");
    }

    private void clearState() {
        combo = 0;
        comboBonus = 0;
        lastGiftName = "";

        feedbackStartedAt = 0;
        feedbackEndsAt = 0;

        observedFeedbackVersion = throwManager.getFeedbackVersion();

        feedbackY = FEEDBACK_Y_WITHOUT_GIFT;
        feedbackPositionUpdatedAt = 0;

        feedback.setEnabled(false);
        feedback.setAlpha(0);
        setEnabled(false);
    }

    @Override
    public void destroy() {
        Overlay.remove(feedback);
        Overlay.remove(this);
        clearState();
    }
}

package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightStatePayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public final class GiftThrowHud extends VerticalLayout implements Bean {

    private static final long FEEDBACK_DURATION_NANOS = 2_500_000_000L;

    private final GiftSelectionManager selectionManager;
    private final GiftThrowManager throwManager;

    private final Text resultText;
    private final Text comboText;
    private final Text actionText;
    private final ProgressBar chargeBar;

    private long observedFeedbackVersion;
    private long feedbackEndsAt;

    private int combo;
    private double comboBonus;

    public GiftThrowHud(GiftSelectionManager selectionManager, GiftThrowManager throwManager) {
        this.selectionManager = selectionManager;
        this.throwManager = throwManager;

        setSpacing(6);
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, -65));
        setInteractive(false);

        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        resultText = new Text()
                .setScale(1.15)
                .setShadow(true)
                .setOriginAndAlign(Relative.CENTER)
                .setPos(new V3(0, -38));

        resultText.setEnabled(false);
        resultText.setSkipRenderWhenPlayerListOpen(true);
        resultText.setSkipRenderWhenDebugInfoOpen(true);

        comboText = new Text()
                .setShadow(true)
                .setOriginAndAlign(Relative.CENTER);

        actionText = new Text()
                .setShadow(true)
                .setOriginAndAlign(Relative.CENTER);

        chargeBar = new ProgressBar()
                .setSize(new V3(110, 5))
                .setOriginAndAlign(Relative.CENTER)
                .setCarveSize(1)
                .setOutline(1)
                .setColor(Palette.BLACK_62);

        chargeBar.setEnabled(false);
        chargeBar.setSkipRenderWhenPlayerListOpen(true);
        chargeBar.setSkipRenderWhenDebugInfoOpen(true);
        chargeBar.setAutoTextOnTimer(false);
        chargeBar.getTextElement().setEnabled(false);
        chargeBar.getBar()
                .setColor(Palette.GRAY_LIGHT)
                .setPosZ(-0.02);

        chargeBar.registerEvent(
                PreTransformEvent.class,
                event -> updateCharge()
        );

        resultText.registerEvent(
                PreTransformEvent.class,
                event -> updateFeedbackAnimation()
        );

        resultText.setInteractive(false);
        comboText.setInteractive(false);
        actionText.setInteractive(false);
        chargeBar.setInteractive(false);

        addChild(
                comboText,
                chargeBar
        );

        registerEvent(
                PreTransformEvent.class,
                event -> updateCharge()
        );
    }

    @Override
    public void init() {
        Overlay.add(this);
        Overlay.add(resultText);

        Enginex.registerEvent(
                GameTickPre.class,
                event -> update()
        );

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
        if (Enginex.getMinecraft().getPlayer() == null) {
            clearState();
            return;
        }

        long version = throwManager.getFeedbackVersion();

        if (version != observedFeedbackVersion) {
            observedFeedbackVersion = version;
            showFeedback();
        }

        boolean screenClear = Enginex.getScreen() == null;
        boolean charging = throwManager.isCharging();
        boolean hasGift = selectionManager.getSelectedGift() != null;

        boolean showCombo = combo > 0 && (hasGift || throwManager.isBusy());

        setEnabled(screenClear && (charging || showCombo));

        comboText.setEnabled(showCombo);
        comboText.setValue(
                "§6Комбо " + combo
                        + " §8· §a+"
                        + Math.round(comboBonus * 100)
                        + "%"
        );

        chargeBar.setEnabled(charging);
        updateCharge();

        resultText.setEnabled(screenClear && System.nanoTime() < feedbackEndsAt);

        updateFeedbackAnimation();
    }

    private void updateFeedbackAnimation() {
        if (feedbackEndsAt == 0) {
            return;
        }

        long now = System.nanoTime();
        long startedAt = feedbackEndsAt - FEEDBACK_DURATION_NANOS;

        double elapsed = Math.max(0.0, (now - startedAt) / 1_000_000_000.0);

        double remaining = Math.max(0.0, (feedbackEndsAt - now) / 1_000_000_000.0);

        double appear = Math.min(1.0, elapsed / 0.15);
        double disappear = Math.min(1.0, remaining / 0.35);

        resultText.setAlpha(Math.min(appear, disappear));

        double easedAppear = 1.0 - Math.pow(1.0 - appear, 3.0);

        resultText.setPos(new V3(0, -38 + (1.0 - easedAppear) * 6));
    }

    private void updateCharge() {
        double progress = throwManager.getChargeProgress();

        chargeBar.setProgressInstant(progress);

        chargeBar.getBar().setColor(progress < 0.35 ? Palette.GREEN : progress < 0.75 ? Palette.YELLOW : Palette.RED);
    }

    private void showFeedback() {
        GiftThrowResultPayload result = throwManager.getLastResult();

        if (result == null) {
            String error = throwManager.getLastError();

            if (error == null || error.isEmpty()) {
                return;
            }

            resultText.setValue("§c" + error);
            feedbackEndsAt = System.nanoTime() + FEEDBACK_DURATION_NANOS;
            return;
        }

        combo = result.getCombo();
        comboBonus = result.getComboBonus();

        switch (result.getResult()) {
            case PERFECT:
                resultText.setValue("§6Идеально! §a+" + result.getReward());
                break;

            case HIT:
                resultText.setValue("§aПопадание! §f+" + result.getReward());
                break;

            case MISS:
                resultText.setValue("§cПромах §7· подарок сохранён");
                break;

            case CANCELLED:
                resultText.setValue("§7Бросок отменён");
                break;
        }

        feedbackEndsAt =
                System.nanoTime() + FEEDBACK_DURATION_NANOS;
    }

    private void clearState() {
        combo = 0;
        comboBonus = 0;
        feedbackEndsAt = 0;

        observedFeedbackVersion = throwManager.getFeedbackVersion();

        chargeBar.setEnabled(false);
        resultText.setEnabled(false);
        resultText.setAlpha(0);
        setEnabled(false);
    }

    @Override
    public void destroy() {
        Overlay.remove(resultText);
        Overlay.remove(this);
        clearState();
    }
}
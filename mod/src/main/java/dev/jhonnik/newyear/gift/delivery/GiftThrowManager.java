package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.sleigh.SleighManager;
import dev.jhonnik.newyear.santa.visual.SantaVisualManager;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.render.CursorRender;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class GiftThrowManager implements Bean {

    private static final long RESPONSE_TIMEOUT_NANOS = 10_000_000_000L;

    private final GiftSelectionManager selectionManager;
    private final GiftHeldRenderer heldRenderer;
    private final SantaVisualManager santaVisualManager;

    private Phase phase = Phase.IDLE;

    private UUID attemptId;
    private UUID giftId;

    private GiftThrowSettings settings;
    private GiftFlightVisual flightVisual;
    private List<GiftThrowTarget> previewTargets = Collections.emptyList();

    private boolean previousRightDown;

    private long pressedAt;
    private long lastProgressAt;
    private long releasedAt;
    private long feedbackVersion;

    private GiftThrowResultPayload lastResult;
    private String lastError = "";

    public GiftThrowManager(
            GiftSelectionManager selectionManager,
            GiftHeldRenderer heldRenderer,
            SantaVisualManager santaVisualManager
    ) {
        this.selectionManager = selectionManager;
        this.heldRenderer = heldRenderer;
        this.santaVisualManager = santaVisualManager;
    }

    @Override
    public void init() {
        heldRenderer.setChargeSource(this::getChargeProgress);
        MessageService.registerListener(
                GiftThrowStatePayload.class,
                GiftThrowStatePayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(
                        () -> handleState(payload)
                )
        );

        MessageService.registerListener(
                GiftThrowResultPayload.class,
                GiftThrowResultPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(
                        () -> handleResult(payload)
                )
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> tick()
        );

        Enginex.registerEvent(MousePress.class, event -> {
            if (event.getButton() != 1 || Enginex.getScreen() != null) {
                return;
            }

            if (selectionManager.getSelectedGift() != null || phase != Phase.IDLE || santaVisualManager.hasInteractionTarget()) {
                event.setCancelled(true);
            }
        });

        Enginex.registerEvent(CursorRender.class, event -> {
            if (Enginex.getMinecraft().getPlayer() != null && Enginex.getScreen() == null && isCharging()) {
                event.setCancelled(true);
            }
        });
    }

    private void tick() {
        if (SleighManager.isFlying()) {
            previousRightDown = Mouse.isButtonDown(1);
            return;
        }
        boolean rightDown = Mouse.isButtonDown(1);

        if (Enginex.getMinecraft().getPlayer() == null) {
            reset();
            previousRightDown = rightDown;
            return;
        }

        if (isCharging()) {
            Gift selected = selectionManager.getSelectedGift();

            boolean selectionChanged = selected == null || !selected.getId().equals(giftId);

            if (Enginex.getScreen() != null || selectionChanged) {
                cancelCharge();
            }
        }

        if (Enginex.getScreen() == null) {
            if (rightDown && !previousRightDown && phase == Phase.IDLE) {
                if (!santaVisualManager.tryInteract()) {
                    start();
                }
            }

            if (!rightDown && previousRightDown && isCharging()) {
                release();
            }
        }

        previousRightDown = rightDown;

        boolean waitingForServer =
                phase == Phase.WAITING_START || phase == Phase.WAITING_FLIGHT || phase == Phase.FLYING;

        if (waitingForServer && System.nanoTime() - lastProgressAt >= RESPONSE_TIMEOUT_NANOS) {
            send(GiftThrowInputPayload.Action.CANCEL);

            lastResult = null;
            lastError = NewYearI18n.GIFT_GIFT_THROW_MANAGER_THROW_NO_RESPONSE;
            feedbackVersion++;

            resetAttempt();
        }
    }

    private void start() {
        Gift selected = selectionManager.getSelectedGift();

        if (selected == null || selectionManager.isPending()) {
            return;
        }

        attemptId = UUID.randomUUID();
        giftId = selected.getId();

        settings = null;
        phase = Phase.WAITING_START;

        pressedAt = System.nanoTime();
        releasedAt = 0;
        lastProgressAt = pressedAt;

        lastError = "";
        lastResult = null;

        send(GiftThrowInputPayload.Action.START);
    }

    private void release() {
        heldRenderer.playThrow(getChargeProgress());
        releasedAt = System.nanoTime();
        phase = Phase.WAITING_FLIGHT;
        lastProgressAt = System.nanoTime();

        send(GiftThrowInputPayload.Action.RELEASE);
    }

    private void cancelCharge() {
        heldRenderer.cancelAnimation();
        send(GiftThrowInputPayload.Action.CANCEL);
        resetAttempt();
    }

    private void handleState(GiftThrowStatePayload payload) {
        if (payload == null
                || payload.getState() == null
                || attemptId == null
                || !attemptId.equals(payload.getAttemptId())) {
            return;
        }

        lastProgressAt = System.nanoTime();

        switch (payload.getState()) {
            case CHARGING:
                settings = payload.getSettings();

                previewTargets = payload.getTargets() == null ? Collections.emptyList() : new ArrayList<>(payload.getTargets());

                if (phase == Phase.WAITING_START) {
                    phase = Phase.CHARGING;
                }
                break;

            case FLYING:
                phase = Phase.FLYING;
                heldRenderer.setHidden(true);

                removeFlightVisual();

                if (payload.getGift() != null
                        && payload.getGift().getDisplay() != null
                        && payload.getGift().getDisplay().isValid()
                        && payload.getSettings() != null) {
                    flightVisual = new GiftFlightVisual(payload);
                    WorldContext.add(flightVisual);
                }
                break;

            case REJECTED:
                heldRenderer.cancelAnimation();
                lastError = payload.getMessage();
                lastResult = null;
                feedbackVersion++;
                resetAttempt();
                break;

            case CANCELLED:
                heldRenderer.cancelAnimation();
                resetAttempt();
                break;
        }
    }

    private void handleResult(GiftThrowResultPayload payload) {
        if (payload == null || attemptId == null || !attemptId.equals(payload.getAttemptId())) {
            return;
        }

        lastResult = payload;
        lastError = "";
        feedbackVersion++;
        resetAttempt();
    }

    public double getChargeProgress() {
        if ((!isCharging() && phase != Phase.WAITING_FLIGHT) || settings == null) {
            return 0;
        }

        long until = releasedAt != 0 ? releasedAt : System.nanoTime();

        double heldTicks = (until - pressedAt) / 50_000_000.0;

        return GiftThrowMath.charge(heldTicks, settings.getChargeTicks());
    }

    public boolean isCharging() {
        return phase == Phase.WAITING_START || phase == Phase.CHARGING;
    }

    public String getStatusText() {
        switch (phase) {
            case WAITING_START:
                return NewYearI18n.GIFT_GIFT_THROW_MANAGER_PREPARING_THROW;

            case CHARGING:
                return NewYearI18n.GIFT_GIFT_THROW_HUD_RELEASE_RMB;

            case WAITING_FLIGHT:
                return NewYearI18n.GIFT_GIFT_THROW_MANAGER_SENDING_THROW;

            case FLYING:
                return NewYearI18n.GIFT_GIFT_THROW_MANAGER_IN_FLIGHT;

            default:
                return NewYearI18n.GIFT_GIFT_THROW_MANAGER_PRESS_RMB_TO_THROW;
        }
    }

    public GiftThrowSettings getPreviewSettings() {
        if (!isCharging() || settings == null) {
            return null;
        }

        return new GiftThrowSettings(
                settings.getChargeTicks(),
                settings.getMinSpeed(),
                settings.getMaxSpeed(),
                settings.getGravity(),
                settings.getMaxFlightTicks()
        );
    }

    public long getFeedbackVersion() {
        return feedbackVersion;
    }

    private void send(GiftThrowInputPayload.Action action) {
        if (attemptId == null) {
            return;
        }

        MessageService.get().sendJson(
                GiftThrowInputPayload.CHANNEL,
                new GiftThrowInputPayload(attemptId, action)
        );
    }

    private void removeFlightVisual() {
        if (flightVisual != null) {
            WorldContext.remove(flightVisual);
            flightVisual.dispose();
            flightVisual = null;
        }
    }

    private void resetAttempt() {
        removeFlightVisual();

        phase = Phase.IDLE;
        attemptId = null;
        giftId = null;
        settings = null;
        releasedAt = 0;
        previewTargets = Collections.emptyList();

        heldRenderer.setHidden(false);
    }

    private void reset() {
        heldRenderer.cancelAnimation();
        resetAttempt();
        lastResult = null;
        lastError = "";
    }

    public List<GiftThrowTarget> getPreviewTargets() {
        return isCharging() ? Collections.unmodifiableList(previewTargets) : Collections.emptyList();
    }

    public GiftThrowResultPayload getLastResult() {
        return lastResult;
    }

    public String getLastError() {
        return lastError;
    }

    public boolean isBusy() {
        return phase != Phase.IDLE;
    }

    @Override
    public void destroy() {
        reset();
    }

    private enum Phase {
        IDLE,
        WAITING_START,
        CHARGING,
        WAITING_FLIGHT,
        FLYING
    }
}

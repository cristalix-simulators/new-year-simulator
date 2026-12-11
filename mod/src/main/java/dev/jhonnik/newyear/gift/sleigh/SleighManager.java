package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.KeyPress;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.render.context.type.Overlay;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SleighManager implements Bean {

    private static final long REQUEST_TIMEOUT_MILLIS = 5000;

    private final SleighStationVisual station;
    private static boolean flying;

    public static boolean isFlying() {
        return flying;
    }

    private final SleighMenu menu = new SleighMenu(this);
    private final SleighFlightHud hud = new SleighFlightHud();
    private final SleighFlightVisual flightVisual = new SleighFlightVisual();
    private SleighPayload.View view;
    private World viewWorld;
    private long receivedAt, revision = -1, menuUpdateAt;
    private UUID pending;
    private long pendingAt;
    private UUID submittedAttempt;

    public SleighManager(TopHudVisibility topHudVisibility, NewYearMenuTheme menuTheme) {
        menuTheme.watchRoot(hud);
        menuTheme.watchRoot(hud.getFuelGauge());
        this.station = new SleighStationVisual(topHudVisibility, this::openMenu);
    }

    public VisualManager<SleighStationData, ?> getStationVisualManager() {
        return station;
    }

    @Override
    public void init() {
        Overlay.get().addChild(hud, hud.getFuelGauge());
        station.init();
        flightVisual.init();
        hud.registerEvent(PreTransformEvent.class, event -> {
            if (flying && view != null) {
                hud.update(view, elapsed(), view.getAttemptId() != null && view.getAttemptId().equals(submittedAttempt));
            }
        });
        MessageService.registerListener(SleighPayload.View.class, SleighPayload.UPDATE,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) {
                return;
            }
            if (flying) {
                event.setCancelled(true);
                return;
            }
        });
        Enginex.registerEvent(KeyPress.class, event -> {
            if (!flying || Enginex.getScreen() != null) {
                return;
            }
            if (event.getKey() == Keyboard.KEY_ESCAPE) {
                return;
            }
            if (event.getKey() == Keyboard.KEY_SPACE && Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) {
                hit();
            }
            if (event.getKey() == Keyboard.KEY_R && Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) {
                send(SleighPayload.Action.STOP, null, false, 0);
            }
            int key = event.getKey();
            if (key == Keyboard.KEY_SPACE || key == Keyboard.KEY_R || key == Keyboard.KEY_W
                    || key == Keyboard.KEY_A || key == Keyboard.KEY_S || key == Keyboard.KEY_D
                    || key == Keyboard.KEY_LSHIFT || key == Keyboard.KEY_LCONTROL) {
                event.setCancelled(true);
            }
        });
    }

    private boolean openMenu() {
        if (pending != null || flying) {
            return false;
        }
        send(SleighPayload.Action.OPEN, null, false, 0);
        return true;
    }

    public boolean isPending() {
        return pending != null;
    }

    public void start(boolean orders) {
        send(SleighPayload.Action.START, null, orders, 0);
    }

    public void refuel(int wood) {
        send(SleighPayload.Action.REFUEL, null, false, wood);
    }

    public void cancelOrder(UUID id) {
        send(SleighPayload.Action.CANCEL_ORDER, id, false, 0);
    }

    public void handIn(UUID id) {
        send(SleighPayload.Action.HAND_IN, id, false, 0);
    }

    public void handInGifts(List<UUID> gifts) {
        send(SleighPayload.Action.HAND_IN_GIFTS, null, false, 0, null, new ArrayList<>(gifts));
    }

    public void upgrade(SleighUpgradeType type) {
        send(SleighPayload.Action.UPGRADE, null, false, 0, type);
    }

    private void send(SleighPayload.Action action, UUID orderId, boolean orders, int wood) {
        send(action, orderId, orders, wood, null);
    }

    private void send(SleighPayload.Action action, UUID orderId, boolean orders, int wood, SleighUpgradeType upgrade) {
        send(action, orderId, orders, wood, upgrade, null);
    }

    private void send(SleighPayload.Action action, UUID orderId, boolean orders, int wood,
                      SleighUpgradeType upgrade, List<UUID> gifts) {
        if (pending != null) {
            return;
        }
        SleighPayload.Request request = new SleighPayload.Request();
        request.setRequestId(UUID.randomUUID());
        request.setAction(action);
        request.setOrderId(orderId);
        request.setGiftIds(gifts);
        request.setOrdersMode(orders);
        request.setWoodCount(wood);
        request.setUpgrade(upgrade);
        if (view != null) {
            request.setSessionId(view.getSessionId());
            request.setAttemptId(view.getAttemptId());
            request.setElapsedMillis(elapsed());
        }
        pending = request.getRequestId();
        pendingAt = System.currentTimeMillis();
        MessageService.get().sendJson(SleighPayload.REQUEST, request);
    }

    private void hit() {
        if (view != null && view.isWindow() && view.getAttemptId() != null
                && !view.getAttemptId().equals(submittedAttempt) && pending == null) {
            flightVisual.dropGift();
            submittedAttempt = view.getAttemptId();
            send(SleighPayload.Action.HIT, null, false, 0);
        }
    }

    private void accept(SleighPayload.View payload) {
        World world = Enginex.getMinecraft().getWorld();
        if (payload == null || world == null || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }
        if (viewWorld != null && viewWorld != world) {
            clearView();
        }
        if (payload.getRevision() <= revision) {
            return;
        }
        revision = payload.getRevision();
        if (payload.getRequestId() != null && payload.getRequestId().equals(pending)) {
            pending = null;
        }
        boolean wasFlying = flying;
        if (payload.isOpen()) {
            pending = null;
        }
        view = payload;
        viewWorld = world;
        receivedAt = System.currentTimeMillis();
        flying = payload.isFlying();
        if (flying && !wasFlying) {
            if (Enginex.getCurrentScreen() == menu) {
                menu.close();
            }
        }
        flightVisual.update(payload, receivedAt);
        if (payload.isOpen() && !flying && Enginex.getScreen() == null) {
            menu.prepare(payload.isDelivery());
            menu.open();
        }
        menu.render(payload);
        menu.updateCountdown(payload, 0);
        if (payload.getError() != null && !payload.getError().isEmpty()) {
            showError(payload.getError());
        }
        hud.setFlightVisible(flying);
        station.tick();
    }

    private void tick() {
        World world = Enginex.getMinecraft().getWorld();
        if (world == null || Enginex.getMinecraft().getPlayer() == null) {
            clearView();
            return;
        }
        if (viewWorld != null && viewWorld != world) {
            clearView();
        }

        long now = System.currentTimeMillis();
        if (pending != null && now - pendingAt > REQUEST_TIMEOUT_MILLIS) {
            pending = null;
            showError(SimulatorI18n.COMMON_UNEXPECTED_ERROR);
        }

        station.tick();
        flightVisual.tick();
        if (Enginex.getCurrentScreen() == menu && view != null && now >= menuUpdateAt) {
            menuUpdateAt = now + 250;
            view.setNearStation(station.isNearStation());
            menu.render(view);
            menu.updateCountdown(view, now - receivedAt);
        }
        // A flight that waits for the choice of the player is not stuck.
        if (flying && view != null && elapsed() > view.getDurationMillis() + 15000) {
            flightVisual.clear();
            hud.setFlightVisible(false);
            flying = false;
            send(SleighPayload.Action.STOP, null, false, 0);
        }
    }

    private void clearView() {
        if (Enginex.getCurrentScreen() == menu) {
            menu.close();
        }
        station.hideHint();
        if (view != null) {
            flightVisual.clear();
            hud.setFlightVisible(false);
        }
        flying = false;
        view = null;
        viewWorld = null;
        pending = null;
        submittedAttempt = null;
        revision = -1;
    }

    private void showError(String error) {
        if (Enginex.getCurrentScreen() == menu) {
            menu.raiseError(error);
        } else {
            hud.showError(error);
        }
    }

    private long elapsed() {
        return view == null ? 0 : view.getElapsedMillis() + System.currentTimeMillis() - receivedAt;
    }

    @Override
    public void destroy() {
        clearView();
        station.destroy();
        flightVisual.destroy();
        Overlay.get().removeChild(hud, hud.getFuelGauge());
    }
}

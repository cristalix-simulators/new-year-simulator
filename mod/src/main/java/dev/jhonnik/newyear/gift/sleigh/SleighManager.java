package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.input.KeyPress;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.render.context.type.Overlay;
import org.lwjgl.input.Keyboard;

import java.util.UUID;

public final class SleighManager implements Bean {

    private final SleighStationVisual station;
    private static boolean flying;

    public static boolean isFlying() {
        return flying;
    }

    private final SleighMenu menu = new SleighMenu(this);
    private final SleighFlightHud hud = new SleighFlightHud();
    private final SleighDeliveryToast deliveryToast = new SleighDeliveryToast(hud);
    private final SleighFlightVisual flightVisual = new SleighFlightVisual();
    private SleighPayload.View view;
    private long receivedAt, revision = -1, menuUpdateAt;
    private UUID pending;
    private long pendingAt;
    private UUID submittedAttempt;

    public SleighManager(TopHudVisibility topHudVisibility, NewYearMenuTheme menuTheme) {
        menuTheme.watchRoot(hud);
        menuTheme.watchRoot(deliveryToast);
        this.station = new SleighStationVisual(topHudVisibility, this::openMenu);
    }

    @Override
    public void init() {
        Overlay.get().addChild(hud, deliveryToast);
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

    private void send(SleighPayload.Action action, UUID orderId, boolean orders, int wood) {
        if (pending != null) {
            return;
        }
        SleighPayload.Request request = new SleighPayload.Request();
        request.setRequestId(UUID.randomUUID());
        request.setAction(action);
        request.setOrderId(orderId);
        request.setOrdersMode(orders);
        request.setWoodCount(wood);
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
        if (payload == null || payload.getRevision() <= revision || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }
        revision = payload.getRevision();
        if (payload.getRequestId() != null && payload.getRequestId().equals(pending)) {
            pending = null;
        }
        if (payload.getDeliveryReward() != null && !payload.getDeliveryReward().isEmpty()) {
            deliveryToast.show(payload.getDeliveryReward());
        }
        boolean wasFlying = flying;
        if (payload.isOpen()) {
            pending = null;
        }
        if (payload.getError() != null && !payload.getError().isEmpty()) {
            hud.showError(payload.getError());
        }
        view = payload;
        receivedAt = System.currentTimeMillis();
        flying = payload.isFlying();
        if (flying && !wasFlying) {
            if (Enginex.getCurrentScreen() == menu) {
                menu.close();
            }
        }
        flightVisual.update(payload, receivedAt);
        if (payload.isOpen() && !flying && Enginex.getScreen() == null) {
            menu.open();
        }
        menu.render(payload);
        hud.setEnabled(flying);
        station.update(payload);
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null || flightVisual.isWorldChanged()) {
            flightVisual.clear();
            hud.setEnabled(false);
            station.clear();
            deliveryToast.setEnabled(false);
            flying = false;
            view = null;
            pending = null;
            revision = -1;
            return;
        }
        station.tick();
        flightVisual.tick();
        long now = System.currentTimeMillis();
        if (pending != null && now - pendingAt > 5000) {
            pending = null;
            if (view != null) {
                menu.render(view);
            }
        }
        if (Enginex.getCurrentScreen() == menu && view != null && now >= menuUpdateAt) {
            menuUpdateAt = now + 250;
            double[] station = view.getStation();
            if (station != null) {
                Entity player = Enginex.getMinecraft().getPlayer();
                double dx = player.getX() - station[0], dy = player.getY() - station[1], dz = player.getZ() - station[2];
                view.setNearStation(dx * dx + dy * dy + dz * dz <= 36);
            }
            menu.render(view);
            menu.updateCountdown(view, now - receivedAt);
        }
        if (flying && view != null && elapsed() > view.getDurationMillis() + 15000) {
            flightVisual.clear();
            hud.setEnabled(false);
            flying = false;
            send(SleighPayload.Action.STOP, null, false, 0);
        }
    }

    private long elapsed() {
        return view == null ? 0 : view.getElapsedMillis() + System.currentTimeMillis() - receivedAt;
    }

    @Override
    public void destroy() {
        flying = false;
        view = null;
        pending = null;
        hud.setEnabled(false);
        station.destroy();
        flightVisual.destroy();
        Overlay.get().removeChild(hud, deliveryToast);
    }
}

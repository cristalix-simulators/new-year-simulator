package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.matswuuu.message.MessageService;
import dev.jhonnik.newyear.gift.delivery.order.OrderNotificationPayload;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

import java.util.UUID;

public final class OrdersMenuManager implements Bean {

    private static final long REFRESH_INTERVAL = 1_000_000_000L;
    private static final long REQUEST_TIMEOUT = 25_000_000_000L;

    private final OrdersMenu menu = new OrdersMenu();

    private UUID activeRequest;

    private long activeRequestedAt;
    private long nextRefreshAt;

    @Override
    public void init() {
        MessageService.registerListener(OrderNotificationPayload.class, OrderNotificationPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    String hint = payload.getKeyCode() == 0
                            ? "§7Назначьте клавишу для заказов в настройках управления"
                            : "§7Все доставки: §f" + Enginex.getClientApi().settingsManager()
                                    .getKeyDisplayString(payload.getKeyCode());
                    SimulatorMod.get().getBean(NotificationService.class).showNotification(
                            new Notification().setMessage(payload.getMessage() + "\n" + hint));
                }));
        MessageService.registerListener(
                OrdersMenuPayload.class,
                OrdersMenuPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(
                        () -> handle(payload)
                )
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> tick()
        );
    }

    private void handle(OrdersMenuPayload payload) {
        if (payload == null) {
            return;
        }

        if (payload.isOpen()) {
            if (Enginex.getMinecraft().getPlayer() == null) {
                return;
            }

            if (Enginex.getScreen() != null && Enginex.getCurrentScreen() != menu) {
                return;
            }

            clearRequests();
            nextRefreshAt = System.nanoTime() + REFRESH_INTERVAL;

            menu.prepareOpen();
            menu.open();
            menu.setPayload(payload);
            return;
        }

        if (Enginex.getCurrentScreen() != menu) {
            return;
        }

        if (activeRequest == null || !activeRequest.equals(payload.getRequestId())) {
            return;
        }
        activeRequest = null;

        menu.setPayload(payload);
    }



    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null || Enginex.getCurrentScreen() != menu) {
            clearRequests();
            return;
        }

        menu.tick();

        long now = System.nanoTime();



        if (activeRequest != null) {
            if (now - activeRequestedAt >= REQUEST_TIMEOUT) {
                activeRequest = null;
                nextRefreshAt = now + 5 * REFRESH_INTERVAL;
            }

            return;
        }

        if (now < nextRefreshAt) {
            return;
        }

        activeRequest = UUID.randomUUID();
        activeRequestedAt = now;
        nextRefreshAt = now + REFRESH_INTERVAL;

        try {
            MessageService.get().sendJson(
                    OrdersMenuRequest.CHANNEL,
                    new OrdersMenuRequest(
                            activeRequest,
                            OrdersMenuRequest.Action.ACTIVE
                    )
            );
        } catch (RuntimeException exception) {
            activeRequest = null;
            nextRefreshAt = now + 5 * REFRESH_INTERVAL;
        }
    }

    private void clearRequests() {
        activeRequest = null;
    }

    @Override
    public void destroy() {
        clearRequests();

        if (Enginex.getCurrentScreen() == menu) {
            menu.close();
        }
    }
}
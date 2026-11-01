package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryService;
import dev.jhonnik.newyear.gift.delivery.order.DeliveryHistoryService;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrder;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.entity.Player;

import java.util.UUID;

@Slf4j
public final class OrdersMenuService {

    private final DayNightService dayNightService;
    private final GiftDeliveryService deliveryService;
    private final GiftOrderService orderService;
    private final DeliveryHistoryService historyService;
    private final MessageService messageService;

    public OrdersMenuService(
            DayNightService dayNightService,
            GiftDeliveryService deliveryService,
            GiftOrderService orderService,
            DeliveryHistoryService historyService,
            MessageService messageService
    ) {
        this.dayNightService = dayNightService;
        this.deliveryService = deliveryService;
        this.orderService = orderService;
        this.historyService = historyService;
        this.messageService = messageService;
    }

    public void open(NewYearPlayer player) {
        if (!isCurrentPlayer(player)) {
            return;
        }

        OrdersMenuPayload payload = new OrdersMenuPayload();
        payload.setOpen(true);

        sendHistory(player, payload, null);
    }

    public void handleRequest(NewYearPlayer player, OrdersMenuRequest request) {
        if (!isCurrentPlayer(player) || request.getRequestId() == null || request.getAction() == null) {
            return;
        }

        OrdersMenuPayload payload = new OrdersMenuPayload();
        payload.setRequestId(request.getRequestId());

        switch (request.getAction()) {
            case ACTIVE -> {
                fillActive(player, payload);
                deliver(player, payload);
            }

            case HISTORY -> sendHistory(player, payload, request.getCursor());
        }
    }

    private void sendHistory(NewYearPlayer player, OrdersMenuPayload payload, String cursor) {
        payload.setHistoryPage(true);

        historyService.loadPage(player, cursor)
                .whenCompleteAsync((page, error) -> {
                    if (!isCurrentPlayer(player)) {
                        return;
                    }

                    if (error != null) {
                        log.error(
                                "Failed to load delivery history. playerId={}",
                                player.getId(),
                                error
                        );

                        payload.setError("Не удалось загрузить историю");
            } else {
                        payload.setHistory(page.entries());
                        payload.setHistoryTotal(page.total());
                        payload.setHistoryCursor(page.cursor());
                        payload.setHasMoreHistory(page.hasMore());
                    }

                    if (payload.isOpen()) {
                        fillActive(player, payload);
                    }

                    deliver(player, payload);
        }, MinecraftServer.SERVER::postToMainThread);
    }

    private void fillActive(NewYearPlayer player, OrdersMenuPayload payload) {
        payload.setNight(dayNightService.isNight());
        payload.getActive().clear();

        if (!payload.isNight()) {
            return;
        }

        Player bukkitPlayer = player.getPlayer();
        Chimney normal = deliveryService.getTarget(player);

        if (normal != null) {
            DeliveryOrderView view = new DeliveryOrderView();

            view.setKind(DeliveryOrderView.Kind.NORMAL);
            view.setStatus(DeliveryOrderView.Status.ACTIVE);
            view.setWorldId(normal.worldId());
            view.setChimneyId(normal.id());
            view.setGiftDisplayName("Любой подарок");
            view.setDistance(distance(bukkitPlayer, normal));
            view.setTargetX(normal.location().getBlockX());
            view.setTargetY(normal.location().getBlockY());
            view.setTargetZ(normal.location().getBlockZ());

            payload.getActive().add(view);
        }

        GiftOrder order = orderService.getActive(player);

        if (order == null) {
            return;
        }

        Chimney chimney = deliveryService.resolveThrowTarget(player, order.getChimney().id(), order.getId());

        if (chimney == null) {
            return;
        }

        DeliveryOrderView view = new DeliveryOrderView();

        view.setId(order.getId());
        view.setKind(DeliveryOrderView.Kind.URGENT);
        view.setStatus(DeliveryOrderView.Status.ACTIVE);
        view.setWorldId(order.getWorldId());
        view.setChimneyId(chimney.id());
        view.setGiftDisplayName(order.getGiftDisplayName());
        view.setGiftDisplay(order.getGiftDisplay());
        view.setGiftRarity(order.getGiftRarity());
        view.setGiftLevel(order.getGiftLevel());
        view.setWrapping(order.getWrapping());
        view.setDistance(distance(bukkitPlayer, chimney));
        view.setTargetX(chimney.location().getBlockX());
        view.setTargetY(chimney.location().getBlockY());
        view.setTargetZ(chimney.location().getBlockZ());

        view.setRemainingMillis(Math.max(0L, order.getExpiresAtMillis() - System.currentTimeMillis()));

        view.setDurationMillis(order.getExpiresAtMillis() - order.getStartedAtMillis());

        view.setMinBonus(order.getMinBonus());
        view.setMaxBonus(order.getMaxBonus());

        payload.getActive().add(view);
    }

    private void deliver(NewYearPlayer player, OrdersMenuPayload payload) {
        if (!isCurrentPlayer(player)) {
            return;
        }

        messageService.send(
                player.getPlayer(),
                OrdersMenuPayload.CHANNEL,
                payload
        );
    }

    private boolean isCurrentPlayer(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();

        return bukkitPlayer != null && bukkitPlayer.isOnline() && bukkitPlayer.getBungeePlayer() == player;
    }

    private double distance(Player player, Chimney chimney) {
        if (!player.getWorld().equals(chimney.location().getWorld())) {
            return - 1;
        }

        return player.getLocation().distance(chimney.location());
    }
}

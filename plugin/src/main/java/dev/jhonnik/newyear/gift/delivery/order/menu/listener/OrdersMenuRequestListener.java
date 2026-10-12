package dev.jhonnik.newyear.gift.delivery.order.menu.listener;

import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersMenuRequest;
import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersMenuService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;

public final class OrdersMenuRequestListener implements PayloadListener<OrdersMenuRequest> {

    private final OrdersMenuService service;

    public OrdersMenuRequestListener(OrdersMenuService service) {
        this.service = service;
    }

    @Override
    public @NonNull String getChannel() {
        return OrdersMenuRequest.CHANNEL;
    }

    @Override
    public @NonNull Class<OrdersMenuRequest> getPayloadType() {
        return OrdersMenuRequest.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull OrdersMenuRequest payload) {
        if (payload.getRequestId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player != null) {
            service.handleRequest(player, payload);
        }
    }
}
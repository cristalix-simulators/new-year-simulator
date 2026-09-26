package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.ChimneyMarkerObject;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.entity.Player;

import java.util.ArrayList;

public class GiftDeliveryInteractionService {

    private final GiftDeliveryService deliveryService;
    private final ChimneyMarkerService markerService;
    private final MessageService messageService;

    public GiftDeliveryInteractionService(
            GiftDeliveryService deliveryService,
            ChimneyMarkerService markerService,
            MessageService messageService
    ) {
        this.deliveryService = deliveryService;
        this.markerService = markerService;
        this.messageService = messageService;

        messageService.registerListener(
                UseChimneyPayload.CHANNEL,
                UseChimneyPayload.class,
                this::handleUse
        );

        messageService.registerListener(
                DeliverGiftPayload.CHANNEL,
                DeliverGiftPayload.class,
                this::handleDelivery
        );
    }

    private void handleUse(Player bukkitPlayer, UseChimneyPayload payload) {
        if (payload == null || payload.getMarkerId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }

        ChimneyMarkerObject marker = markerService.getMarker(payload.getMarkerId());

        if (marker == null || !deliveryService.canUse(player, marker.getChimney())) {
            bukkitPlayer.sendMessage("§cПодойдите к своему отмеченному дымоходу ночью.");
            return;
        }

        messageService.send(
                bukkitPlayer,
                OpenGiftDeliveryPayload.CHANNEL,
                new OpenGiftDeliveryPayload(
                        marker.getId(),
                        new ArrayList<>(player.getInventory().getItems(Gift.class))
                )
        );
    }

    private void handleDelivery(Player bukkitPlayer, DeliverGiftPayload payload) {
        if (payload == null || payload.getMarkerId() == null || payload.getGiftId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }

        ChimneyMarkerObject marker = markerService.getMarker(payload.getMarkerId());

        DeliveryResult result;
        if (marker == null) {
            result = DeliveryResult.rejected("§cЦель доставки больше недоступна.");
        } else {
            result = deliveryService.deliver(
                    player,
                    marker.getChimney(),
                    payload.getGiftId()
            );
        }

        if (result.success()) {
            markerService.syncPlayer(player);
        }

        messageService.send(
                bukkitPlayer,
                GiftDeliveryResultPayload.CHANNEL,
                new GiftDeliveryResultPayload(result.success(), result.message())
        );
    }
}

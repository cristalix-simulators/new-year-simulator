package dev.jhonnik.newyear.gift.delivery.listener;

import dev.jhonnik.newyear.gift.delivery.GiftSelectionService;
import dev.jhonnik.newyear.gift.delivery.SelectDeliveryGiftPayload;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;

public class SelectDeliveryGiftPayloadListener implements PayloadListener<SelectDeliveryGiftPayload> {

    private final GiftSelectionService selectionService;

    public SelectDeliveryGiftPayloadListener(GiftSelectionService selectionService) {
        this.selectionService = selectionService;
    }

    @Override
    public @NonNull String getChannel() {
        return SelectDeliveryGiftPayload.CHANNEL;
    }

    @Override
    public @NonNull Class<SelectDeliveryGiftPayload> getPayloadType() {
        return SelectDeliveryGiftPayload.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull SelectDeliveryGiftPayload payload) {
        if (payload == null || payload.getRequestId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            return;
        }

        selectionService.select(player, payload);
    }
}

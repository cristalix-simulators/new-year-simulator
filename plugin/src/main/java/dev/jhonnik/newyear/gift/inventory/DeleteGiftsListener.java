package dev.jhonnik.newyear.gift.inventory;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class DeleteGiftsListener implements PayloadListener<DeleteItemsUpdatePayload> {

    private final NewYearPlayerService playerService;

    public DeleteGiftsListener(NewYearPlayerService playerService) {
        this.playerService = playerService;
    }

    @Override
    public @NonNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public @NonNull Class<DeleteItemsUpdatePayload> getPayloadType() {
        return DeleteItemsUpdatePayload.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull DeleteItemsUpdatePayload payload) {
        if (!Gift.SECTION.equals(payload.getPageId())
                || payload.getItemIds() == null
                || payload.getItemIds().isEmpty()) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            return;
        }

        Set<UUID> giftIds = player.getInventory()
                .getItems(Gift.class)
                .stream()
                .map(Gift::getId)
                .filter(id -> !player.getCraftDelivery().isReserved(id))
                .filter(payload.getItemIds()::contains)
                .collect(Collectors.toSet());

        playerService.takeItemsByIds(player, giftIds);
    }
}

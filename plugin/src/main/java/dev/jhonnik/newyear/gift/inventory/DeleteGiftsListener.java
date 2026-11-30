package dev.jhonnik.newyear.gift.inventory;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.player.inventory.DeleteInventoryItemsListener;

/**
 * Deletes gifts, except the ones reserved for a delivery that is being crafted.
 */
public class DeleteGiftsListener extends DeleteInventoryItemsListener<Gift> {

    public DeleteGiftsListener(NewYearPlayerService playerService) {
        super(playerService, Gift.SECTION, Gift.class, Gift::getId,
                (player, gift) -> !player.getCraftDelivery().isReserved(gift.getId()));
    }

}

package dev.jhonnik.newyear.gift.inventory;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.player.inventory.DeleteInventoryItemsListener;

/**
 * Deletes gifts, except the locked ones.
 */
public class DeleteGiftsListener extends DeleteInventoryItemsListener<Gift> {

    public DeleteGiftsListener(NewYearPlayerService playerService, GiftLockService giftLocks) {
        super(playerService, Gift.SECTION, Gift.class, Gift::getId,
                (player, gift) -> !giftLocks.isLocked(player, gift.getId()));
    }

}

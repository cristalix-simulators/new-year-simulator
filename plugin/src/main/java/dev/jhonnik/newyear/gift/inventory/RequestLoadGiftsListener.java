package dev.jhonnik.newyear.gift.inventory;

import com.mongodb.lang.NonNull;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.gift.GiftReservationsPayload;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;

public class RequestLoadGiftsListener implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    private final MessageService messageService;

    private final GiftLockService giftLocks;

    public RequestLoadGiftsListener(InventoryMenu inventoryMenu,
                                    MessageService messageService,
                                    GiftLockService giftLocks) {
        this.giftLocks = giftLocks;
        this.inventoryMenu = inventoryMenu;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NonNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!Gift.SECTION.equals(payload.getPageId())) {
            return;
        }

        NewYearPlayer simulatorPlayer = player.getBungeePlayer();
        messageService.send(player, GiftReservationsPayload.CHANNEL,
                new GiftReservationsPayload(simulatorPlayer.getId(), giftLocks.lockedGiftIds(simulatorPlayer)));

        inventoryMenu.loadItems(
                simulatorPlayer,
                Gift.SECTION,
                -1,
                payload.getOffset(),
                payload.getSortSettings()
        );
    }
}

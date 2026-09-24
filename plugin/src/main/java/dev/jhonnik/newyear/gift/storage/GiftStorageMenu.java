package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.entity.Player;

import java.util.ArrayList;

public class GiftStorageMenu {

    private final GiftStorageService giftStorageService;
    private final MessageService messageService;

    public GiftStorageMenu(GiftStorageService giftStorageService, MessageService messageService) {
        this.giftStorageService = giftStorageService;
        this.messageService = messageService;

        messageService.registerListener(
                NewYearChannel.WITHDRAW_GIFTS_FROM_STORAGE,
                WithdrawGiftsFromStoragePayload.class,
                this::withdraw
        );

        messageService.registerListener(
                NewYearChannel.DELETE_GIFTS_FROM_STORAGE,
                DeleteGiftsFromStoragePayload.class,
                this::delete
        );
    }

    public void open(NewYearPlayer player) {
        int inventoryLimit = player.getInventory().getLimit(Gift.TYPE);
        int inventoryCount = player.getInventory().getItems(Gift.class).size();

        GiftStoragePayload payload = new GiftStoragePayload(
                new ArrayList<>(player.getGiftStorage()),
                giftStorageService.getCapacity(player),
                inventoryCount,
                inventoryLimit
        );

        messageService.send(
                player.getPlayer(),
                NewYearChannel.OPEN_GIFT_STORAGE,
                payload
        );
    }

    private void withdraw(Player bukkitPlayer, WithdrawGiftsFromStoragePayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload == null) {
            return;
        }

        giftStorageService.withdraw(player, payload.getGiftIds());

        open(player);
    }

    private void delete(Player bukkitPlayer, DeleteGiftsFromStoragePayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload == null) {
            return;
        }

        giftStorageService.delete(player, payload.getGiftIds());

        open(player);
    }
}

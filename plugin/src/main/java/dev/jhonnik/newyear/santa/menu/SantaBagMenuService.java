package dev.jhonnik.newyear.santa.menu;

import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.santa.SantaBag;
import dev.jhonnik.newyear.santa.SantaService;
import dev.jhonnik.newyear.santa.visual.SantaVisualService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

@Slf4j
public final class SantaBagMenuService {

    private final GiftLockService giftLocks;
    private final SantaService santaService;
    private final SantaVisualService visualService;
    private final MessageService messageService;

    public SantaBagMenuService(SantaService santaService, SantaVisualService visualService, MessageService messageService,
                               GiftLockService giftLocks) {
        this.giftLocks = giftLocks;
        this.santaService = santaService;
        this.visualService = visualService;
        this.messageService = messageService;
    }

    public void open(NewYearPlayer player, UUID requestId, String worldId) {
        String error = null;

        try {
            santaService.requireUsableBag(player, worldId);
        } catch (MenuException exception) {
            error = exception.getMessage();
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to open Santa bag menu. playerId={}, requestId={}",
                    player.getId(),
                    requestId,
                    exception
            );

            error = NewYearI18n.SANTA_SANTA_BAG_MENU_SERVICE_OPEN_FAILED;
        }

        send(player, requestId, worldId, 0, error);
    }

    public void contribute(NewYearPlayer player, UUID requestId, String worldId, Collection<UUID> giftIds) {
        int acceptedCount = 0;
        String error = null;

        try {
            acceptedCount = santaService.contributeGifts(player, worldId, giftIds).size();
        } catch (MenuException exception) {
            error = exception.getMessage();
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to contribute gifts. playerId={}, requestId={}",
                    player.getId(),
                    requestId,
                    exception
            );

            error = NewYearI18n.SANTA_SANTA_BAG_MENU_SERVICE_SUBMIT_FAILED;
        }

        send(player, requestId, worldId, acceptedCount, error);

        if (acceptedCount > 0) {
            visualService.updateBag(santaService.getBag(worldId));
        }
    }

    private void send(
            NewYearPlayer player,
            UUID requestId,
            String worldId,
            int acceptedCount,
            String error
    ) {
        boolean canContribute = false;

        try {
            santaService.requireUsableBag(player, worldId);
            canContribute = true;
        } catch (MenuException exception) {
            boolean filledByContribution = acceptedCount > 0
                    && NewYearI18n.SANTA_SANTA_SERVICE_BAG_ALREADY_FULL.equals(exception.getMessage());
            if (error == null && !filledByContribution) {
                error = exception.getMessage();
            }
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to check Santa bag availability. playerId={}, worldId={}",
                    player.getId(),
                    worldId,
                    exception
            );

            if (error == null) {
                error = NewYearI18n.SANTA_SANTA_BAG_MENU_SERVICE_CHECK_FAILED;
            }
        }

        SantaBag bag = santaService.getBag(worldId);

        messageService.send(
                player.getPlayer(),
                SantaBagMenuPayload.CHANNEL,
                new SantaBagMenuPayload(
                        requestId,
                        worldId,
                        new ArrayList<>(player.getInventory().getItems(Gift.class)),
                        giftLocks.lockedGiftIds(player),
                        bag == null ? 0 : bag.getProgress(),
                        bag == null ? 0 : bag.getTarget(),
                        bag == null ? Map.of() : bag.getConfig().getBag().getGiftWeights(),
                        acceptedCount,
                        canContribute,
                        error
                )
        );
    }
}

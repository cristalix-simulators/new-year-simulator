package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.player.NewYearPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Says which gifts may not be upgraded, deleted, given to Santa or delivered by a regular flight: the ones an order
 * waits for and the one the guide delivery needs.
 */
public class GiftLockService {

    private final GuideGiftService guideGiftService;

    public GiftLockService(GuideGiftService guideGiftService) {
        this.guideGiftService = guideGiftService;
    }

    public boolean isLocked(NewYearPlayer player, UUID giftId) {
        return player.getCraftDelivery().isReserved(giftId) || isGuideGift(player, giftId);
    }

    public Set<UUID> lockedGiftIds(NewYearPlayer player) {
        Set<UUID> locked = new HashSet<>(player.getCraftDelivery().reservedGiftIds());
        UUID guideGiftId = player.getGuideGift().getGiftId();
        if (isGuideGift(player, guideGiftId)) {
            locked.add(guideGiftId);
        }
        return locked;
    }

    /**
     * Only while the guide still asks for the delivery, a skipped guide releases the gift.
     */
    private boolean isGuideGift(NewYearPlayer player, UUID giftId) {
        return player.getGuideGift().matchesGift(giftId) && guideGiftService.getCurrentRequirement(player).isPresent();
    }

}

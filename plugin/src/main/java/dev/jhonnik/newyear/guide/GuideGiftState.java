package dev.jhonnik.newyear.guide;

import lombok.Data;

import java.util.UUID;

@Data
public final class GuideGiftState {

    private UUID giftId;
    private String worldId;
    private String chimneyId;
    private boolean delivered;

    public boolean isAssigned() {
        return giftId != null && worldId != null && chimneyId != null;
    }

    public boolean matchesGift(UUID candidateId) {
        return !delivered && giftId != null && giftId.equals(candidateId);
    }

    public boolean matchesDelivery(UUID candidateGiftId, String candidateWorldId, String candidateChimneyId) {
        return isAssigned()
                && matchesGift(candidateGiftId)
                && worldId.equals(candidateWorldId)
                && chimneyId.equals(candidateChimneyId);
    }

    public GuideGiftState copy() {
        GuideGiftState copy = new GuideGiftState();
        copy.giftId = giftId;
        copy.worldId = worldId;
        copy.chimneyId = chimneyId;
        copy.delivered = delivered;
        return copy;
    }
}
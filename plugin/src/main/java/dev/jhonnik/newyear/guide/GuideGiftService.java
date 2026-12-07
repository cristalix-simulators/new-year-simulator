package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.config.GuideDeliveryTarget;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.GuideService;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

public final class GuideGiftService {

    private final GuideService guideService;
    private final ConfigSupplier<GiftDeliveryConfig> deliveryConfig;

    public GuideGiftService(GuideService guideService, ConfigSupplier<GiftDeliveryConfig> deliveryConfig) {
        this.guideService = guideService;
        this.deliveryConfig = deliveryConfig;
    }

    public GuideDeliveryTarget getTarget() {
        return deliveryConfig.get().getGuideTarget();
    }

    /**
     * Whether the guide gift reached the chimney the guide asks for now.
     */
    public boolean isDelivered(NewYearPlayer player) {
        GuideGiftState state = player.getGuideGift();
        return state.isDelivered() && getTarget().matches(state.getWorldId(), state.getChimneyId());
    }

    public Optional<DeliverGuideGiftRequirement> getCurrentRequirement(NewYearPlayer player) {
        var guideState = player.getGuideState();
        if (guideState.isSkipped() || guideState.isCompleted() || guideState.getCurrentStageId() == null) {
            return Optional.empty();
        }

        return guideService.getStage(guideState.getCurrentStageId())
                .flatMap(stage -> stage.getRequirements().stream()
                        .map(requirement -> requirement.getRequirement())
                        .filter(DeliverGuideGiftRequirement.class::isInstance)
                        .map(DeliverGuideGiftRequirement.class::cast)
                        .findFirst());
    }

    public void prepare(NewYearPlayer player) {
        if (getCurrentRequirement(player).isEmpty()) {
            return;
        }

        GuideGiftState state = player.getGuideGift();
        if (state.isDelivered()) {
            return;
        }

        GuideDeliveryTarget target = getTarget();
        state.setWorldId(target.getWorldId());
        state.setChimneyId(target.getChimneyId());

        if (findGift(player, state.getGiftId()).isPresent()) {
            return;
        }

        Gift gift = findAvailableGift(player).orElse(null);
        state.setGiftId(gift == null ? null : gift.getId());
    }

    public void selectGift(NewYearPlayer player, UUID giftId) {
        if (hasPendingDelivery(player) && findGift(player, giftId).isPresent()) {
            player.getGuideGift().setGiftId(giftId);
        }
    }

    /**
     * A pure read. The gift is picked by {@link #prepare}, which the guide calls every second.
     */
    public boolean hasPendingDelivery(NewYearPlayer player) {
        GuideGiftState state = player.getGuideGift();

        return state.isAssigned()
                && !state.isDelivered()
                && getTarget().matches(state.getWorldId(), state.getChimneyId())
                && getCurrentRequirement(player).isPresent()
                && findGift(player, state.getGiftId()).isPresent();
    }

    public boolean matchesDelivery(NewYearPlayer player, UUID giftId, String worldId, String chimneyId) {
        return hasPendingDelivery(player) && player.getGuideGift().matchesDelivery(giftId, worldId, chimneyId);
    }

    private Optional<Gift> findGift(NewYearPlayer player, UUID giftId) {
        if (giftId == null) {
            return Optional.empty();
        }

        return getAvailableGifts(player)
                .filter(gift -> giftId.equals(gift.getId()))
                .findFirst();
    }

    /**
     * A gift that no order waits for, if there is one.
     */
    private Optional<Gift> findAvailableGift(NewYearPlayer player) {
        return getAvailableGifts(player)
                .filter(gift -> gift.getId() != null)
                .min(Comparator.<Gift, Boolean>comparing(gift -> player.getCraftDelivery().isReserved(gift.getId()))
                        .thenComparing(Gift::getId));
    }

    private Stream<Gift> getAvailableGifts(NewYearPlayer player) {
        return player.getInventory().getItems(Gift.class).stream();
    }
}

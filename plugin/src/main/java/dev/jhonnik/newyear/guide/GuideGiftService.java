package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.guide.GuideService;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

public final class GuideGiftService {

    private final GuideService guideService;

    public GuideGiftService(GuideService guideService) {
        this.guideService = guideService;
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
        getCurrentRequirement(player).ifPresent(requirement -> {
            GuideGiftState state = player.getGuideGift();

            if (state.isDelivered()) {
                return;
            }

            state.setWorldId(requirement.getWorldId());
            state.setChimneyId(requirement.getChimneyId());

            if (findGift(player, state.getGiftId()).isPresent()) {
                return;
            }

            Gift gift = findAvailableGift(player).orElse(null);
            state.setGiftId(gift == null ? null : gift.getId());
        });
    }

    public void selectGift(NewYearPlayer player, UUID giftId) {
        if (hasPendingDelivery(player) && findGift(player, giftId).isPresent()) {
            player.getGuideGift().setGiftId(giftId);
        }
    }

    public boolean hasPendingDelivery(NewYearPlayer player) {
        prepare(player);
        GuideGiftState state = player.getGuideGift();

        return state.isAssigned()
                && !state.isDelivered()
                && getCurrentRequirement(player)
                .filter(requirement ->
                        requirement.getWorldId().equals(state.getWorldId())
                                && requirement.getChimneyId().equals(state.getChimneyId()))
                .isPresent();
    }

    public boolean canDeliverAnytime(NewYearPlayer player, UUID giftId) {
        return hasPendingDelivery(player) && player.getGuideGift().matchesGift(giftId);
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

    private Optional<Gift> findAvailableGift(NewYearPlayer player) {
        return getAvailableGifts(player)
                .filter(gift -> gift.getId() != null)
                .min(Comparator.comparing(Gift::getId));
    }

    private Stream<Gift> getAvailableGifts(NewYearPlayer player) {
        return player.getInventory().getItems(Gift.class).stream();
    }
}
package dev.jhonnik.newyear.guide.requirement;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;

public final class DeliverGuideGiftRequirementHandler
        implements RequirementHandler<
        GuideRequirementContext,
        DeliverGuideGiftRequirement> {

    private final GuideGiftService guideGifts;

    public DeliverGuideGiftRequirementHandler(GuideGiftService guideGifts) {
        this.guideGifts = guideGifts;
    }

    @Override
    public BigNumber getRequired(DeliverGuideGiftRequirement requirement) {
        return new BigNumber(1, 0);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context, DeliverGuideGiftRequirement requirement) {
        if (!(context.getSimulatorPlayer() instanceof NewYearPlayer player)) {
            return BigNumber.ZERO;
        }

        return guideGifts.isDelivered(player) ? new BigNumber(1, 0) : BigNumber.ZERO;
    }

    @Override
    public RequirementDescription getDescription(GuideRequirementContext context, DeliverGuideGiftRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(NewYearI18n.GIFT_FIRST_SLEIGH_DELIVERY)
                .build();
    }
}
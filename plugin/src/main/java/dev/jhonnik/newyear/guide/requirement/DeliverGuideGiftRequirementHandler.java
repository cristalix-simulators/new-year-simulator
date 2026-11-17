package dev.jhonnik.newyear.guide.requirement;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.guide.GuideGiftState;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;

public final class DeliverGuideGiftRequirementHandler
        implements RequirementHandler<
        GuideRequirementContext,
        DeliverGuideGiftRequirement> {

    @Override
    public BigNumber getRequired(DeliverGuideGiftRequirement requirement) {
        return new BigNumber(1, 0);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context, DeliverGuideGiftRequirement requirement) {
        if (!(context.getSimulatorPlayer() instanceof NewYearPlayer player)) {
            return BigNumber.ZERO;
        }

        GuideGiftState state = player.getGuideGift();

        boolean completed = state.isDelivered()
                && requirement.getWorldId().equals(state.getWorldId())
                && requirement.getChimneyId().equals(state.getChimneyId());

        return completed ? new BigNumber(1, 0) : BigNumber.ZERO;
    }

    @Override
    public RequirementDescription getDescription(GuideRequirementContext context, DeliverGuideGiftRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(NewYearI18n.GIFT_FIRST_SLEIGH_DELIVERY)
                .build();
    }
}
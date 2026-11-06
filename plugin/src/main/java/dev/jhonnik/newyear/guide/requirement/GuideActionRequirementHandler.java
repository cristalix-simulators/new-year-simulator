package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.BigNumberRequirementHandler;

public final class GuideActionRequirementHandler
        extends BigNumberRequirementHandler<GuideRequirementContext, GuideActionRequirement> {
    @Override
    public BigNumber getCompleted(GuideRequirementContext context, GuideActionRequirement requirement) {
        return context.getSimulatorPlayer().getStatistic(requirement.getStatistic());
    }

    @Override
    public RequirementDescription getDescription(GuideRequirementContext context, GuideActionRequirement requirement) {
        return RequirementDescription.builder().displayName(requirement.getDisplayName()).build();
    }
}

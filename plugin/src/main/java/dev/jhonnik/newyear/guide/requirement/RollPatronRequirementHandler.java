package dev.jhonnik.newyear.guide.requirement;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;

public final class RollPatronRequirementHandler
        implements RequirementHandler<GuideRequirementContext, RollPatronRequirement> {
    @Override
    public BigNumber getRequired(RollPatronRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context, RollPatronRequirement requirement) {
        NewYearPlayer player = (NewYearPlayer) context.getSimulatorPlayer();
        return player.getPatrons().getRolls().isEmpty() ? BigNumber.ZERO : new BigNumber(1);
    }

    @Override
    public RequirementDescription getDescription(GuideRequirementContext context, RollPatronRequirement requirement) {
        return RequirementDescription.builder().displayName(NewYearI18n.GUIDE_ROLL_PATRON_REQUIREMENT_HANDLER_GET_PATRON).build();
    }
}

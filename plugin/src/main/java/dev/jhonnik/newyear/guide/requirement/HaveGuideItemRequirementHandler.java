package dev.jhonnik.newyear.guide.requirement;

import dev.jhonnik.newyear.level.LevelledGameObject;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.BigNumberRequirementHandler;

public final class HaveGuideItemRequirementHandler
        extends BigNumberRequirementHandler<
        GuideRequirementContext,
        HaveGuideItemRequirement> {

    @Override
    public BigNumber getCompleted(GuideRequirementContext context, HaveGuideItemRequirement requirement) {
        return context.getSimulatorPlayer().getInventory().getItems(GameObject.class).stream()
                .filter(item -> requirement.getItemName().equals(item.getName()))
                .filter(item -> requirement.getLevel() == null
                        || item instanceof LevelledGameObject levelled && levelled.getLevel() == requirement.getLevel())
                .map(item -> item instanceof CountableItem countable ? countable.getQuantity() : new BigNumber(1, 0))
                .reduce(BigNumber.ZERO, BigNumber::add);
    }

    @Override
    public RequirementDescription getDescription(GuideRequirementContext context, HaveGuideItemRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(requirement.getDisplayName())
                .build();
    }
}

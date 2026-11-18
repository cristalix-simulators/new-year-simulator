package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementData;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeLevelDefinition;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.rebirth.RebirthRequirement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ToolUpgradeViewFactory {

    private final ToolService toolService;
    private final RequirementService requirementService;

    public ToolUpgradeViewFactory(ToolService toolService, RequirementService requirementService) {
        this.toolService = toolService;
        this.requirementService = requirementService;
    }

    private static double calculateProgress(BigNumber current, BigNumber required) {
        if (required == null || required.lessThanOrEqual(BigNumber.ZERO)) {
            return 1.0;
        }
        if (current == null || current.lessThanOrEqual(BigNumber.ZERO)) {
            return 0.0;
        }
        if (current.greaterThanOrEqual(required)) {
            return 1.0;
        }

        double progress = current.divide(required).toDouble();
        return Math.max(0.0, Math.min(1.0, progress));
    }

    public List<ToolUpgradeView> createAll(NewYearPlayer player, Tool tool) {
        ToolDefinition toolDefinition = toolService.getDefinition(tool.getName())
                .orElseThrow(() -> new IllegalStateException("Tool definition not found: " + tool.getName()));

        return toolDefinition.getUpgrades().entrySet().stream()
                .map(entry -> create(player, tool, entry.getKey(), entry.getValue()))
                .toList();
    }

    private ToolUpgradeView create(NewYearPlayer player, Tool tool, String upgradeId, ToolUpgradeDefinition upgrade) {
        int currentLevel = tool.getUpgradeLevel(upgradeId);
        ToolUpgradeLevelDefinition nextLevel = upgrade.getNextLevel(currentLevel).orElse(null);
        double currentValue = upgrade.getValue(currentLevel);

        if (nextLevel == null) {
            String formattedValue = upgrade.getFormat().format(currentValue);
            return new ToolUpgradeView(
                    upgradeId,
                    upgrade.getDisplayName(),
                    upgrade.getDescription(),
                    currentLevel,
                    currentLevel,
                    Collections.emptyList(),
                    formattedValue,
                    formattedValue,
                    true,
                    false
            );
        }

        List<RequirementData> conditions = createConditions(player, nextLevel);
        boolean purchasable = conditions.stream().allMatch(condition -> condition.getProgress() >= 1.0);

        return new ToolUpgradeView(
                upgradeId,
                upgrade.getDisplayName(),
                upgrade.getDescription(),
                currentLevel,
                nextLevel.getLevel(),
                conditions,
                upgrade.getFormat().format(currentValue),
                upgrade.getFormat().format(nextLevel.getValue()),
                false,
                purchasable
        );
    }

    private List<RequirementData> createConditions(NewYearPlayer player, ToolUpgradeLevelDefinition level) {
        List<RequirementData> conditions = new ArrayList<>();
        addCostConditions(player, level, conditions);
        addRequirementConditions(player, level, conditions);
        return conditions;
    }

    private void addCostConditions(NewYearPlayer player, ToolUpgradeLevelDefinition level, List<RequirementData> conditions) {
        for (GameResource cost : toolService.createCost(level)) {
            GameResource balance = player.requireResource(cost.getName());
            BigNumber current = balance.getValue();
            BigNumber required = cost.getValue();

            double progress = calculateProgress(current, required);

            var textDisplay = cost.getTextDisplay();
            String resourceLabel = textDisplay != null && textDisplay.isValid()
                    ? textDisplay.getText()
                    : cost.getDisplayName();
            RequirementDescription description =
                    RequirementDescription.builder()
                            .displayName(SimulatorI18n.of(
                                    NewYearI18n.TOOL_UPGRADE_COST_NAME, cost.getFormattedValue(), resourceLabel
                            ))
                            .build();

            RequirementData condition = new RequirementData();
            condition.setDescription(description);
            condition.setCompleted(current);
            condition.setRequired(required);
            condition.setProgress(progress);
            conditions.add(condition);
        }
    }

    private void addRequirementConditions(
            NewYearPlayer player,
            ToolUpgradeLevelDefinition level,
            List<RequirementData> conditions
    ) {
        PlayerRequirementContext context = new PlayerRequirementContext(player);

        for (Requirement requirement : level.getRequirements()) {
            RequirementData condition = requirementService.getRequirementData(context, requirement);
            if (requirement instanceof RebirthRequirement) {
                condition.setDescription(RequirementDescription.builder()
                        .displayName(SimulatorI18n.of(
                                NewYearI18n.TOOL_UPGRADE_COST_NAME, condition.getRequired().getFormatted(), "\uE0CE"
                        ))
                        .build());
            }
            conditions.add(condition);
        }
    }
}

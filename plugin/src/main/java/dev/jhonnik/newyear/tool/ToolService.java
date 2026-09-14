package dev.jhonnik.newyear.tool;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.config.ToolConfig;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeLevelDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ToolService {

    private final ConfigSupplier<ToolConfig> config;
    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService<?> playerService;
    private final RequirementService requirementService;

    public ToolService(
            ConfigSupplier<ToolConfig> config,
            GameObjectService gameObjectService,
            SimulatorPlayerService<?> playerService,
            RequirementService requirementService
    ) {
        this.config = config;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.requirementService = requirementService;
    }

    public void initialize(NewYearPlayer player) {
        gameObjectService.normalize(player.getTools().values());

        for (Map.Entry<String, String> entry : config.get().getDefaultTools().entrySet()) {
            String category = entry.getKey();
            String defaultToolName = entry.getValue();

            if (!player.hasTool(defaultToolName)) {
                Tool tool = gameObjectService.create(defaultToolName);
                player.addTool(tool);
            }

            if (player.getSelectedTool(category).isEmpty()) {
                player.selectTool(category, defaultToolName);
            }
        }
    }

    public List<GameResource> createCost(ToolUpgradeLevelDefinition level) {
        return level.getCost().entrySet().stream()
                .map(entry -> {
                    GameResource resource = gameObjectService.create(entry.getKey());

                    resource.setValue(entry.getValue().copy());
                    return resource;
                })
                .collect(Collectors.toList());
    }

    public boolean hasEnoughCost(NewYearPlayer player, ToolUpgradeLevelDefinition level) {
        return playerService.hasEnoughItems(player, createCost(level));
    }

    public boolean areRequirementsCompleted(NewYearPlayer player, ToolUpgradeLevelDefinition level) {
        PlayerRequirementContext context = new PlayerRequirementContext(player);

        return requirementService.areRequirementsCompleted(level, context);
    }

    public boolean canPurchaseUpgrade(NewYearPlayer player, Tool tool, String upgradeId) {
        ToolUpgradeDefinition upgradeDefinition = getUpgradeDefinition(tool, upgradeId).orElse(null);

        if (upgradeDefinition == null) return false;

        ToolUpgradeLevelDefinition nextLevel =
                upgradeDefinition.getNextLevel(tool.getUpgradeLevel(upgradeId)).orElse(null);

        if (nextLevel == null) return false;

        return hasEnoughCost(player, nextLevel) && areRequirementsCompleted(player, nextLevel);
    }

    public boolean tryPurchaseUpgrade(NewYearPlayer player, String toolName, String upgradeId) {
        if (toolName == null || upgradeId == null) {
            return false;
        }

        synchronized (player) {
            Tool tool = player.getTool(toolName).orElse(null);
            if (tool == null) return false;

            ToolUpgradeDefinition upgradeDefinition = getUpgradeDefinition(tool, upgradeId).orElse(null);

            if (upgradeDefinition == null) return false;

            ToolUpgradeLevelDefinition nextLevel =
                    upgradeDefinition.getNextLevel(tool.getUpgradeLevel(upgradeId)).orElse(null);

            if (nextLevel == null) return false;

            if (!hasEnoughCost(player, nextLevel)) return false;

            if (!areRequirementsCompleted(player, nextLevel)) return false;

            playerService.takeItems(
                    player,
                    createCost(nextLevel)
            );

            tool.setUpgradeLevel(
                    upgradeId,
                    nextLevel.getLevel()
            );

            return true;
        }
    }

    public Optional<ToolDefinition> getDefinition(String toolName) {
        return config.get().getTool(toolName);
    }

    public Optional<ToolUpgradeDefinition> getUpgradeDefinition(Tool tool, String upgradeId) {
        return getDefinition(tool.getName())
                .flatMap(definition -> definition.getUpgrade(upgradeId));
    }

    public double getUpgradeValue(Tool tool, String upgradeId) {
        ToolUpgradeDefinition definition = getUpgradeDefinition(tool, upgradeId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Unknown upgrade '" +
                                        upgradeId +
                                        "' for tool '" +
                                        tool.getName() + "'"
                        )
                );

        return definition.getValue(
                tool.getUpgradeLevel(upgradeId)
        );
    }
}

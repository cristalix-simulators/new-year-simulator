package dev.jhonnik.newyear.tool;

import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;

import java.util.HashMap;

public class ToolFactory implements GameObjectFactory<ToolDefinition, Tool> {

    @Override
    public Class<?> getDefinitionType() {
        return ToolDefinition.class;
    }

    @Override
    public Tool create(ToolDefinition toolDefinition) {
        Tool tool = new Tool();

        tool.setName(toolDefinition.getName());
        tool.setUpgradeLevels(new HashMap<>());

        normalize(toolDefinition, tool);
        return tool;
    }

    @Override
    public void normalize(ToolDefinition definition, Tool tool) {
        if (!definition.supports(tool)) return;

        tool.setCategory(definition.getCategory());
        tool.setDisplayName(definition.getDisplayName());
        tool.setDescription(definition.getDescription());
        tool.setDisplay(definition.getItemDisplay());

        if (tool.getUpgradeLevels() == null) {
            tool.setUpgradeLevels(new HashMap<>());
        }

        tool.getUpgradeLevels().keySet()
                .removeIf(upgradeId -> !definition.getUpgrades().containsKey(upgradeId));
    }
}

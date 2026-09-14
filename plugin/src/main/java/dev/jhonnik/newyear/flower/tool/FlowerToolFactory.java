package dev.jhonnik.newyear.flower.tool;

import dev.jhonnik.newyear.flower.tool.config.FlowerToolDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;

public class FlowerToolFactory implements GameObjectFactory<FlowerToolDefinition, FlowerTool> {

    @Override
    public Class<?> getDefinitionType() {
        return FlowerToolDefinition.class;
    }

    @Override
    public FlowerTool create(FlowerToolDefinition definition) {
        FlowerTool tool = new FlowerTool();

        tool.setName(definition.getName());
        tool.setEfficiencyLevel(0);
        tool.setDoubleDropLevel(0);

        normalize(definition, tool);
        return tool;
    }

    @Override
    public void normalize(FlowerToolDefinition definition, FlowerTool tool) {
        if (!definition.supports(tool)) {
            return;
        }

        tool.setDisplayName(definition.getDisplayName());
        tool.setDescription(definition.getDescription());
        tool.setDisplay(definition.getItemDisplay());
    }
}

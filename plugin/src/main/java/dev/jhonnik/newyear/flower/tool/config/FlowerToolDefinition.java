package dev.jhonnik.newyear.flower.tool.config;

import dev.jhonnik.newyear.flower.tool.FlowerTool;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FlowerToolDefinition implements GameObjectDefinition<FlowerTool> {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ItemDisplay itemDisplay;

    @Valid
    @NotNull
    private FlowerToolUpgradeDefinition efficiency;

    @Valid
    @NotNull
    private FlowerToolUpgradeDefinition doubleDrop;

    @Override
    public Display getDisplay() {
        return itemDisplay;
    }
}

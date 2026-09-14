package dev.jhonnik.newyear.flower.tool.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class FlowerToolConfig implements GameObjectConfig {

    @Valid
    @NotEmpty
    private Set<FlowerToolDefinition> tools;

    @NotBlank
    private String zone = "flower-zone";

    @NotBlank
    private String defaultTool = "regular-flower-tool";

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return tools;
    }
}

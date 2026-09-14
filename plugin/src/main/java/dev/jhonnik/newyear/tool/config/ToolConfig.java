package dev.jhonnik.newyear.tool.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.*;

@Data
public class ToolConfig implements GameObjectConfig {

    @NotEmpty
    private Map<String, String> defaultTools = new LinkedHashMap<>();

    @Valid
    @NotEmpty
    private Set<ToolDefinition> tools = new LinkedHashSet<>();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return tools;
    }

    public Optional<ToolDefinition> getTool(String toolName) {
        return tools.stream()
                .filter(tool -> tool.getName().equals(toolName))
                .findFirst();
    }
}

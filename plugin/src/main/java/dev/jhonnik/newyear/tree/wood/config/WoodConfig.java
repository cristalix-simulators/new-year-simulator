package dev.jhonnik.newyear.tree.wood.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class WoodConfig implements GameObjectConfig {

    @Valid
    @NotEmpty
    private Set<WoodDefinition> woods = new LinkedHashSet<>();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return woods;
    }
}

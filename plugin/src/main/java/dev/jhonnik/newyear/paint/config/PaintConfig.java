package dev.jhonnik.newyear.paint.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class PaintConfig implements GameObjectConfig {

    @Valid
    @NotEmpty
    private Set<PaintDefinition> paints = new LinkedHashSet<>();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return paints;
    }
}

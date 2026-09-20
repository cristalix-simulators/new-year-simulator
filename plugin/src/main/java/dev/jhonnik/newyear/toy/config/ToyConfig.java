package dev.jhonnik.newyear.toy.config;

import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

@Data
public class ToyConfig implements GameObjectConfig {

    @NotNull
    @DecimalMin("0.0")
    private double minWeight;

    @NotNull
    @DecimalMin("0.0")
    private double maxWeight;

    @NotNull
    private Map<ToyCondition, Integer> conditions;

    @NotNull
    private Map<Rarity, Integer> rarities;

    @Valid
    @NotEmpty
    private Set<ToyDefinition> toys;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return toys;
    }
}

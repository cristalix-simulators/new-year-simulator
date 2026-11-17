package dev.jhonnik.newyear.toy.config;

import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ToyDefinition implements GameObjectDefinition<Toy> {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;
    @NotNull
    private ModelDisplay modelDisplay;

    @NotNull
    private Rarity rarity;

    @Positive
    private double chance;

    @NotBlank
    private String worldId;

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }
}

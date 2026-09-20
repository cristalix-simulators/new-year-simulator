package dev.jhonnik.newyear.toy.config;

import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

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

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }
}

package dev.jhonnik.newyear.tree.config;

import dev.jhonnik.newyear.tree.Wood;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WoodDefinition implements GameObjectDefinition<Wood>, HasRarityDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ItemDisplay itemDisplay;

    @NotNull
    private Rarity rarity;

    @Override
    public Display getDisplay() {
        return itemDisplay;
    }
}

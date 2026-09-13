package dev.jhonnik.newyear.gift.config;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class GiftDefinition implements GameObjectDefinition<Gift>, HasRarityDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @NotNull
    private ItemDisplay itemDisplay;

    @NotNull
    private Rarity rarity;

    @NotNull
    private BigNumber minPrice;

    @NotNull
    private BigNumber maxPrice;

    @Override
    public Display getDisplay() {
        return itemDisplay;
    }
}

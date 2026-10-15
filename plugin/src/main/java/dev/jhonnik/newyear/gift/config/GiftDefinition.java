package dev.jhonnik.newyear.gift.config;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class GiftDefinition implements GameObjectDefinition<Gift>, HasRarityDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @NotNull
    private Rarity rarity;

    @Valid
    @NotEmpty
    private List<GiftLevelDefinition> levels;

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

    public GiftLevelDefinition requireLevel(int level) {
        if (level < 1) {
            throw new IllegalArgumentException("Gift level must be positive");
        }

        GiftLevelDefinition result = levels.stream()
                .filter(entry -> entry.getLevel() == level)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Gift '" + name + "' has no price configuration for level " + level
                ));

        if (result.getMinPrice().lessThan(BigNumber.ZERO)) {
            throw new IllegalArgumentException("minPrice cannot be negative");
        }

        if (result.getMaxPrice().lessThan(BigNumber.ZERO)) {
            throw new IllegalArgumentException("maxPrice cannot be negative");
        }

        if (result.getMinPrice().greaterThan(result.getMaxPrice())) {
            throw new IllegalArgumentException("Gift '" + name + "', level " + level + ": minPrice > maxPrice");
        }

        return result;
    }

    @Override
    public List<String> getExtraDescription() {
        return HasRarityDefinition.super.getExtraDescription();
    }
}

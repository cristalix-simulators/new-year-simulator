package dev.jhonnik.newyear.wrappingpaper.config;

import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class WrappingPaperDefinition implements GameObjectDefinition<WrappingPaper>, HasRarityDefinition {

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

    @Override
    public List<String> getExtraDescription() {
        return HasRarityDefinition.super.getExtraDescription();
    }
}

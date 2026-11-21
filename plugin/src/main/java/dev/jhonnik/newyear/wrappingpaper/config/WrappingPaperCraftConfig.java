package dev.jhonnik.newyear.wrappingpaper.config;

import dev.jhonnik.newyear.wrappingpaper.button.config.WrappingPaperCraftStationDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class WrappingPaperCraftConfig {

    @NotEmpty
    private List<@Valid WrappingPaperCraftRecipeDefinition> recipes;

    @NotEmpty
    private List<@Valid WrappingPaperCraftStationDefinition> stations;
}

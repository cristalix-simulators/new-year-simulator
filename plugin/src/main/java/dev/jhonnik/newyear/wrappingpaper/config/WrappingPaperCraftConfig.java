package dev.jhonnik.newyear.wrappingpaper.config;

import dev.jhonnik.newyear.wrappingpaper.button.config.WrappingPaperCraftStationDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class WrappingPaperCraftConfig {

    @Valid
    @NotEmpty
    private List<WrappingPaperCraftRecipeDefinition> recipes;

    @Valid
    @NotEmpty
    private List<WrappingPaperCraftStationDefinition> stations;
}

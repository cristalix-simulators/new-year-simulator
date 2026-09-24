package dev.jhonnik.newyear.gift.storage.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GiftStorageDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String point;

    @NotBlank
    private String displayName;

    @NotNull
    private ModelDisplay modelDisplay;

    @DecimalMin(value = "0.0", inclusive = false)
    private double nameHeight = 2.8;
}
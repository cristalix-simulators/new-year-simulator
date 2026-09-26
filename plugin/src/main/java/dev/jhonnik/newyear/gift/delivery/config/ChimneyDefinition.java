package dev.jhonnik.newyear.gift.delivery.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChimneyDefinition {

    @NotBlank
    private String id;

    @NotBlank
    private String worldId;

    @NotBlank
    private String point;

    private double markerOffsetY = 1.2;

    @DecimalMin(value = "0.0", inclusive = false)
    private double interactionSize = 0.8;
}

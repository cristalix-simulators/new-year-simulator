package dev.jhonnik.newyear.santa.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SantaLocationDefinition {

    @NotBlank
    private String worldId;

    @NotBlank
    private String bagPoint;

    @Min(1)
    private int target = 100;

    @Valid
    @NotNull
    private SantaFlightAreaDefinition flightArea;

    @NotBlank
    private String rewardPool;
}

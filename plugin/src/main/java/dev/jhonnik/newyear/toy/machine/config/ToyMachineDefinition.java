package dev.jhonnik.newyear.toy.machine.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;

@Data
public class ToyMachineDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String point;

    @NotBlank
    private String displayName;

    @NotNull
    private Duration cooldown;

    @NotNull
    private ModelDisplay modelDisplay;

    private String donateProductId;

    @Min(1)
    private int level = 1;
}

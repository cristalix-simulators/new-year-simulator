package dev.jhonnik.newyear.flower.tool.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FlowerToolUpgradeLevelDefinition {

    @Min(1)
    private int level;

    @NotNull
    private BigNumber price;

    @DecimalMin("0.0")
    private double value;
}

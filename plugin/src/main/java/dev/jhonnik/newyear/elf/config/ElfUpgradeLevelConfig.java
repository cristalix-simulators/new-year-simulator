package dev.jhonnik.newyear.elf.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ElfUpgradeLevelConfig {

    @Min(1)
    private int level;

    @DecimalMin(value = "0.0", inclusive = false)
    private double value;

    @NotNull
    private BigNumber cost = new BigNumber();
}

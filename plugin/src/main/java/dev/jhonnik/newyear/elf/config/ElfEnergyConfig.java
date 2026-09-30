package dev.jhonnik.newyear.elf.config;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

@Data
public class ElfEnergyConfig {

    @DecimalMin("0.0")
    private double initial = 100;

    @DecimalMin(value = "0.0", inclusive = false)
    private double maximum = 100;

    @DecimalMin("0.0")
    private double regenerationPerMinute = 10;

    @DecimalMin("0.0")
    private double restartThreshold = 30;
}

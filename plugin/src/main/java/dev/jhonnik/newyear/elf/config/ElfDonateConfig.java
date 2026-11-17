package dev.jhonnik.newyear.elf.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ElfDonateConfig {

    @NotBlank
    private String tirelessPerkId = "tireless-elves";

    @NotBlank
    private String offlineWorkPerkId = "offline-elf-income";

    @NotBlank
    private String extraEnergyPerkId = "extra-energy";

    @DecimalMin("1.0")
    private double energyCapacityMultiplier = 2;

    @NotBlank
    private String fastEnergyRecoveryPerkId = "fast-energy-recovery";

    @DecimalMin(value = "0.0", inclusive = false)
    private double energyRecoveryMultiplier = 2;

    @NotBlank
    private String extraSlotPerkId = "extra-elf-slot";

    @Min(0)
    private int additionalSlotsPerSection = 1;
}

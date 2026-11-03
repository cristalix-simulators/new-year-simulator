package dev.jhonnik.newyear.flower.tool.config;

import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FlowerToolConfig implements ZoneToolConfig {

    @NotNull
    private BigNumber baseDamage = new BigNumber(10);

    @NotBlank
    private String zone = "flower-zone";

    @NotBlank
    private String toolCategory = "shears";
}

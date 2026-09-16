package dev.jhonnik.newyear.flower.tool.config;

import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;


@Data
public class FlowerToolConfig implements ZoneToolConfig {

    @NotBlank
    private String zone = "flower-zone";

    @NotBlank
    private String toolCategory = "shears";

}

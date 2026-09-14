package dev.jhonnik.newyear.flower.tool.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


@Data
public class FlowerToolConfig {

    @NotBlank
    private String zone = "flower-zone";

    @NotBlank
    private String toolCategory = "shears";

}

package dev.jhonnik.newyear.tree.tool.config;

import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TreeToolConfig implements ZoneToolConfig {

    @NotBlank
    private String zone = "tree-zone";

    @NotBlank
    private String toolCategory = "axe";
}

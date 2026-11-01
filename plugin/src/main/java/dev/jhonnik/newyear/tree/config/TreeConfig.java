package dev.jhonnik.newyear.tree.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class TreeConfig {

    @NotBlank
    private String schematicPrefix = "tree-";

    @NotBlank
    private String placementPointSuffix = "-p";

    @NotBlank
    private String resourceName = "wood";

    @DecimalMin("1.0")
    @DecimalMax("10.0")
    private double weakSpotDamageMultiplier = 2.0;

    @DecimalMin("0.08")
    @DecimalMax("0.22")
    private double weakSpotHalfSize = 0.18;

    @Valid
    @NotEmpty
    private Map<@NotBlank String, @NotNull TreeDefinition > trees = new LinkedHashMap<>();

    public TreeDefinition requireDefinition(String schematicName) {
        TreeDefinition definition = trees.get(schematicName);

        if (definition == null) {
            throw new IllegalArgumentException("Missing tree definition for schematic '" + schematicName + "'");
        }

        return definition;
    }
}

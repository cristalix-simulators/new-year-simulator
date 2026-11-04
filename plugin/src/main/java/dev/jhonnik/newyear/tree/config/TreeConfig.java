package dev.jhonnik.newyear.tree.config;

import jakarta.validation.Valid;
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

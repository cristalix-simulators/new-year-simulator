package dev.jhonnik.newyear.tool.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.HasRequirements;
import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Data
public class ToolUpgradeLevelDefinition implements HasRequirements {

    @Min(1)
    private int level;

    @DecimalMin("0.0")
    private double value;

    private Map<@NotBlank String, @NotNull BigNumber> cost = new LinkedHashMap<>();

    private Set<@Valid Requirement> requirements = new LinkedHashSet<>();
}

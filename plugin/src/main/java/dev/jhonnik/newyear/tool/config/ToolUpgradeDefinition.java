package dev.jhonnik.newyear.tool.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Data
public class ToolUpgradeDefinition {

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    private ToolUpgradeValueFormat format = ToolUpgradeValueFormat.NUMBER;

    @DecimalMin("0.0")
    private double initialValue;

    @Valid
    @NotEmpty
    private List<ToolUpgradeLevelDefinition> levels;

    public double getValue(int level) {
        if (level <= 0) return initialValue;

        return getLevel(level)
                .map(ToolUpgradeLevelDefinition::getValue)
                .orElse(initialValue);
    }

    public Optional<ToolUpgradeLevelDefinition> getLevel(int level) {
        return levels.stream()
                .filter(definition -> definition.getLevel() == level)
                .findFirst();
    }

    public Optional<ToolUpgradeLevelDefinition> getNextLevel(int currentLevel) {
        return levels.stream()
                .filter(definition -> definition.getLevel() > currentLevel)
                .min(Comparator.comparingInt(ToolUpgradeLevelDefinition::getLevel));
    }

    public boolean isMaximumLevel(int currentLevel) {
        return getNextLevel(currentLevel).isEmpty();
    }
}

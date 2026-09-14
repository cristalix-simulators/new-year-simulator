package dev.jhonnik.newyear.flower.tool.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Data
public class FlowerToolUpgradeDefinition {

    @DecimalMin("0.0")
    private double initialValue;

    @Valid
    @NotEmpty
    private List<FlowerToolUpgradeLevelDefinition> levels;

    public double getValue(int level) {
        if (level <= 0) {
            return initialValue;
        }

        return getLevel(level)
                .map(FlowerToolUpgradeLevelDefinition::getValue)
                .orElse(initialValue);
    }

    public Optional<FlowerToolUpgradeLevelDefinition> getLevel(int level) {
        return levels.stream()
                .filter(definition -> definition.getLevel() == level)
                .findFirst();
    }

    public Optional<FlowerToolUpgradeLevelDefinition> getNextLevel(int currentLevel) {
        return levels.stream()
                .filter(definition -> definition.getLevel() > currentLevel)
                .min(Comparator.comparingInt(FlowerToolUpgradeLevelDefinition::getLevel));
    }

    public boolean isMaxLevel(int currentLevel) {
        return getNextLevel(currentLevel).isEmpty();
    }
}

package dev.jhonnik.newyear.elf.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Data
public class ElfUpgradeConfig {

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotEmpty
    private List<ElfUpgradeLevelConfig> levels = new ArrayList<>();

    public Optional<ElfUpgradeLevelConfig> getLevel(int level) {
        return levels.stream()
                .filter(definition -> definition.getLevel() == level)
                .findFirst();
    }

    public Optional<ElfUpgradeLevelConfig> getNextLevel(int currentLevel) {
        return levels.stream()
                .filter(definition -> definition.getLevel() > currentLevel)
                .min(Comparator.comparingInt(ElfUpgradeLevelConfig::getLevel));
    }

    public boolean isMaximumLevel(int currentLevel) {
        return getNextLevel(currentLevel).isEmpty();
    }
}

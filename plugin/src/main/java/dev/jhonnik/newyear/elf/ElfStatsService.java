package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.elf.config.ElfUpgradeLevelConfig;

import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.config.ToolConfig;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.matswuuu.config.ConfigSupplier;

import java.time.Duration;

public class ElfStatsService {

    private final ConfigSupplier<ToolConfig> toolConfig;

    public ElfStatsService(ConfigSupplier<ToolConfig> toolConfig) {
        this.toolConfig = toolConfig;
    }

    public ElfStats resolve(NewYearPlayer player, ElfState elf, ElfSection section, ElfSectionConfig sectionConfig) {
        double efficiency = resolveValue(
                elf,
                sectionConfig,
                ElfUpgradeType.EFFICIENCY,
                sectionConfig.getInitialEfficiency()
        );

        double capacity = resolveValue(
                elf,
                sectionConfig,
                ElfUpgradeType.CAPACITY,
                sectionConfig.getInitialCapacity()
        );

        long cycleDurationMillis = resolveDuration(
                elf,
                sectionConfig,
                ElfUpgradeType.SPEED,
                sectionConfig.getInitialCycleDuration()
        );

        long deliveryDurationMillis = resolveDuration(
                elf,
                sectionConfig,
                ElfUpgradeType.DELIVERY_SPEED,
                sectionConfig.getInitialDeliveryDuration()
        );

        return new ElfStats(
                efficiency,
                capacity,
                Math.max(1, (long) Math.ceil(cycleDurationMillis / getToolSpeedMultiplier(player, section))),
                deliveryDurationMillis,
                resolveValue(elf, sectionConfig, ElfUpgradeType.ENERGY_EFFICIENCY, sectionConfig.getEnergyPerCycle())
        );
    }

    private double getToolSpeedMultiplier(NewYearPlayer player, ElfSection section) {
        String category = switch (section) {
            case WOOD -> TreeToolStatsService.TOOL_CATEGORY;
            case FLOWERS -> FlowerToolStatsService.TOOL_CATEGORY;
            case GIFTS -> null;
        };
        if (category == null) {
            return 1;
        }

        return toolConfig.get().getTools().stream()
                .filter(tool -> category.equals(tool.getCategory()))
                .filter(tool -> tool.getElfWorkSpeedMultiplier() > 1)
                .filter(tool -> tool.getDonateProductId() != null && !tool.getDonateProductId().isBlank())
                .filter(tool -> player.hasTool(tool.getName()))
                .mapToDouble(ToolDefinition::getElfWorkSpeedMultiplier)
                .max()
                .orElse(1);
    }

    private double resolveValue(
            ElfState elf,
            ElfSectionConfig sectionConfig,
            ElfUpgradeType upgradeType,
            double initialValue
    ) {
        int level = elf.getUpgradeLevel(upgradeType);
        if (level <= 0) return initialValue;

        ElfUpgradeLevelConfig levelConfig = sectionConfig.requireUpgrade(upgradeType).getLevel(level)
                .orElseThrow(() -> new IllegalStateException(
                        "Elf upgrade level is not configured: upgradeType="
                                + upgradeType
                                + ", level="
                                + level
                ));

        return levelConfig.getValue();
    }

    private long resolveDuration(
            ElfState elf,
            ElfSectionConfig sectionConfig,
            ElfUpgradeType upgradeType,
            Duration initialDuration
    ) {
        int level = elf.getUpgradeLevel(upgradeType);

        if (level <= 0) {
            return requirePositiveDuration(initialDuration, upgradeType);
        }

        ElfUpgradeLevelConfig levelConfig = sectionConfig.requireUpgrade(upgradeType).getLevel(level)
                .orElseThrow(() -> new IllegalStateException(
                        "Elf duration upgrade level is not configured: upgradeType="
                                + upgradeType
                                + ", level="
                                + level
                ));

        double millis = levelConfig.getValue() * 1_000.0;

        if (!Double.isFinite(millis) || millis <= 0) {
            throw new IllegalStateException(
                    "Invalid elf duration upgrade value: upgradeType="
                            + upgradeType
                            + ", level="
                            + level
                            + ", value="
                            + levelConfig.getValue()
            );
        }

        return Math.max(1, (long) Math.ceil(millis));
    }

    private long requirePositiveDuration(Duration duration, ElfUpgradeType upgradeType) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalStateException(
                    "Invalid initial elf duration: " + upgradeType
            );
        }

        return duration.toMillis();
    }
}

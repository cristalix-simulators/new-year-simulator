package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.elf.config.ElfUpgradeLevelConfig;

import java.time.Duration;

public class ElfStatsService {

    public ElfStats resolve(ElfState elf, ElfSectionConfig sectionConfig) {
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
                cycleDurationMillis,
                deliveryDurationMillis,
                resolveValue(elf, sectionConfig, ElfUpgradeType.ENERGY_EFFICIENCY, sectionConfig.getEnergyPerCycle())
        );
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

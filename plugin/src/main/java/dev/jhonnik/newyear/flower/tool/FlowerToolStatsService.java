package dev.jhonnik.newyear.flower.tool;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.tool.config.FlowerToolConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public class FlowerToolStatsService {

    public static final String TOOL_CATEGORY = "shears";
    public static final String DAMAGE_UPGRADE = "damage";
    public static final String ATTACK_SPEED_UPGRADE = "attack-speed";
    public static final String DOUBLE_DROP_UPGRADE = "double-drop";
    public static final String SNOWFLAKE_DROP_UPGRADE = "snowflake-drop";

    private final ZoneToolService zoneToolService;
    private final ToolService toolService;
    private final NewYearStatService newYearStatService;
    private final ConfigSupplier<FlowerToolConfig> config;

    public FlowerToolStatsService(
            ZoneToolService zoneToolService,
            ToolService toolService,
            NewYearStatService newYearStatService,
            ConfigSupplier<FlowerToolConfig> config
    ) {
        this.zoneToolService = zoneToolService;
        this.toolService = toolService;
        this.newYearStatService = newYearStatService;
        this.config = config;
    }

    public boolean canHit(NewYearPlayer player) {
        return getActiveShears(player) != null;
    }

    public BigNumber getDamage(NewYearPlayer player) {
        Tool shears = getActiveShears(player);
        if (shears == null) {
            return BigNumber.ZERO;
        }

        BigNumber base = config.get().getBaseDamage();
        double damageMultiplier = getUpgradeValue(shears, DAMAGE_UPGRADE, 1.0);
        if (base == null || !Double.isFinite(base.getMantissa())
                || base.lessThanOrEqual(BigNumber.ZERO)
                || !Double.isFinite(damageMultiplier) || damageMultiplier <= 0) {
            throw new IllegalStateException("Invalid shears damage: " + shears.getName());
        }
        return base.multiply(damageMultiplier);
    }

    public long getCooldownMillis(NewYearPlayer player) {
        Tool shears = getActiveShears(player);
        if (shears == null) {
            return 0;
        }

        Duration base = toolService.getDefinition(shears.getName())
                .orElseThrow()
                .getUseCooldown();
        if (base == null || base.toMillis() <= 0) {
            throw new IllegalStateException("Shears use cooldown is required: " + shears.getName());
        }
        double attackSpeed = getUpgradeValue(shears, ATTACK_SPEED_UPGRADE, 1.0);
        if (!Double.isFinite(attackSpeed) || attackSpeed <= 0) {
            throw new IllegalStateException("Invalid shears attack speed: " + shears.getName());
        }
        double speed = newYearStatService.getPositiveMultiplier(player, NewYearStat.HARVEST_SPEED);
        return Math.max(50L, (long) Math.ceil(base.toMillis() / attackSpeed / speed));
    }

    public double getDoubleDropChance(NewYearPlayer player) {
        Tool shears = getActiveShears(player);

        if (shears == null) {
            return 0;
        }

        return Math.max(0, Math.min(1, getUpgradeValue(shears, DOUBLE_DROP_UPGRADE, 0)));
    }

    public boolean shouldDoubleDrop(NewYearPlayer player) {
        return ThreadLocalRandom.current().nextDouble() < getDoubleDropChance(player);
    }

    public double getSnowflakeMultiplier(NewYearPlayer player) {
        Tool shears = getActiveShears(player);

        if (shears == null) {
            return 1.0;
        }

        return Math.max(0.0, getUpgradeValue(shears, SNOWFLAKE_DROP_UPGRADE, 1.0));
    }

    private double getUpgradeValue(Tool tool, String upgradeId, double defaultValue) {
        return toolService
                .getUpgradeDefinition(tool, upgradeId)
                .map(upgrade -> upgrade.getValue(tool.getUpgradeLevel(upgradeId)))
                .orElse(defaultValue);
    }

    private Tool getActiveShears(NewYearPlayer player) {
        return zoneToolService
                .getActiveTool(player, TOOL_CATEGORY)
                .orElse(null);
    }
}

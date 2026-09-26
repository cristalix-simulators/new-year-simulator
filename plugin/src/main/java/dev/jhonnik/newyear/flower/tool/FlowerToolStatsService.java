package dev.jhonnik.newyear.flower.tool;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestSpeedProvider;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;

import java.util.concurrent.ThreadLocalRandom;

public class FlowerToolStatsService implements FlowerHarvestSpeedProvider {

    public static final String TOOL_CATEGORY = "shears";
    public static final String EFFICIENCY_UPGRADE = "efficiency";
    public static final String DOUBLE_DROP_UPGRADE = "double-drop";
    public static final String SNOWFLAKE_DROP_UPGRADE = "snowflake-drop";

    private final ZoneToolService zoneToolService;
    private final ToolService toolService;

    public FlowerToolStatsService(ZoneToolService zoneToolService, ToolService toolService) {
        this.zoneToolService = zoneToolService;
        this.toolService = toolService;
    }

    @Override
    public double getSpeedMultiplier(NewYearPlayer player, SpawnedFlower flower) {
        Tool shears = getActiveShears(player);

        if (shears == null) {
            return 0;
        }

        return Math.max(0, getUpgradeValue(shears, EFFICIENCY_UPGRADE, 1.0));
    }

    public long getEffectiveHarvestDurationMillis(NewYearPlayer player, long baseHarvestDurationMillis) {
        Tool shears = getActiveShears(player);

        if (shears == null) {
            return baseHarvestDurationMillis;
        }

        double multiplier = Math.max(0.0, getUpgradeValue(shears, EFFICIENCY_UPGRADE, 1.0));

        if (multiplier <= 0.0) {
            return baseHarvestDurationMillis;
        }

        return Math.max(1L, Math.round(baseHarvestDurationMillis / multiplier));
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

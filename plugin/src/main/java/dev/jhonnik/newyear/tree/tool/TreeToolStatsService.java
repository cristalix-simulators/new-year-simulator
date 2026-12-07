package dev.jhonnik.newyear.tree.tool;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;

import java.time.Duration;

public class TreeToolStatsService {

    public static final String TOOL_CATEGORY = "axe";
    public static final String STRENGTH_UPGRADE = "strength";
    public static final String EFFICIENCY_UPGRADE = "efficiency";
    public static final String SNOWFLAKE_DROP_UPGRADE = "snowflake-drop";

    private final ZoneToolService zoneToolService;
    private final ToolService toolService;
    private final NewYearStatService newYearStatService;

    public TreeToolStatsService(ZoneToolService zoneToolService, ToolService toolService, NewYearStatService newYearStatService) {
        this.zoneToolService = zoneToolService;
        this.toolService = toolService;
        this.newYearStatService = newYearStatService;
    }

    public boolean isInTreeZone(NewYearPlayer player) {
        return zoneToolService.isInCategory(player, TOOL_CATEGORY);
    }

    public boolean canHit(NewYearPlayer player) {
        return getActiveAxe(player) != null;
    }

    public int getStrength(NewYearPlayer player) {
        Tool axe = getActiveAxe(player);

        if (axe == null) return 0;

        double value = toolService
                .getUpgradeDefinition(axe, STRENGTH_UPGRADE)
                .map(upgrade -> upgrade.getValue(axe.getUpgradeLevel(STRENGTH_UPGRADE)))
                .orElse(1.0);

        return Math.max(1, (int) Math.floor(value));
    }

    public long getCooldownMillis(NewYearPlayer player) {
        Tool axe = getActiveAxe(player);
        if (axe == null) {
            return 0;
        }

        Duration base = toolService.getDefinition(axe.getName())
                .orElseThrow()
                .getUseCooldown();

        if (base == null) {
            return 0;
        }

        double efficiency = toolService
                .getUpgradeDefinition(axe, EFFICIENCY_UPGRADE)
                .map(upgrade -> upgrade.getValue(axe.getUpgradeLevel(EFFICIENCY_UPGRADE)))
                .orElse(1.0);

        if (!Double.isFinite(efficiency) || efficiency <= 0.0) {
            throw new IllegalStateException("Axe efficiency must be finite and positive: " + axe.getName());
        }

        double equipmentMultiplier = newYearStatService.getMultiplierAsDouble(player, NewYearStat.HARVEST_SPEED);

        double cooldownMillis = base.toMillis() / efficiency / equipmentMultiplier;

        return Math.max(50L, Math.round(cooldownMillis));
    }

    public double getSnowflakeMultiplier(NewYearPlayer player) {
        Tool axe = getActiveAxe(player);

        if (axe == null) {
            return 1.0;
        }

        return toolService
                .getUpgradeDefinition(axe, SNOWFLAKE_DROP_UPGRADE)
                .map(upgrade -> Math.max(
                        0.0,
                        upgrade.getValue(axe.getUpgradeLevel(SNOWFLAKE_DROP_UPGRADE))
                ))
                .orElse(1.0);
    }

    private Tool getActiveAxe(NewYearPlayer player) {
        return zoneToolService.getActiveTool(player, TOOL_CATEGORY).orElse(null);
    }
}

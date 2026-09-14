package dev.jhonnik.newyear.tool;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class Tool implements GameObject {

    public static final String TYPE = "tool";

    private String name;

    private String category;

    private String displayName;
    private String description;
    private ItemDisplay display;

    private Map<String, Integer> upgradeLevels = new HashMap<>();

    @Override
    public Display getDisplay() {
        return display;
    }

    public int getUpgradeLevel(String upgradeId) {
        Integer level = upgradeLevels.get(upgradeId);
        return level == null ? 0 : level;
    }

    public void setUpgradeLevel(String upgradeId, int level) {
        if (level <= 0) upgradeLevels.remove(upgradeId);
        else upgradeLevels.put(upgradeId, level);
    }
}

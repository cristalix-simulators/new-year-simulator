package dev.jhonnik.newyear.flower.tool;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.List;

@Data
public class FlowerTool implements GameObject {

    public static final String TYPE = "flower-tool";

    private String name;
    private String displayName;
    private String description;
    private ItemDisplay display;

    private int efficiencyLevel;
    private int doubleDropLevel;

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDisplayNameColor() {
        return GameObject.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        return GameObject.super.getExtraDescription();
    }

    @Override
    public Display getDisplay() {
        return display;
    }
}

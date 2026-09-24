package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class Wood implements NewYearResourceObject, LevelledGameObject {

    public static final String TYPE = "wood";

    private String name;
    private String displayName;
    private String description;

    private ItemDisplay display;
    private BigNumber quantity;
    private int level = 1;

    @Override
    public int getOrder() {
        return 1;
    }

    @Override
    public Display getDisplay() {
        return display;
    }

    @Override
    public List<String> getExtraDescription() {
        return Collections.singletonList("Уровень: §a" + level);
    }
}

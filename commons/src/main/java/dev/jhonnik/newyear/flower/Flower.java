package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class Flower implements NewYearResourceObject, HasRarity, LevelledGameObject {

    public static final String TYPE = "flower";

    private String name;
    private String displayName;
    private String description;
    private ModelDisplay modelDisplay;
    private BigNumber quantity;
    private Rarity rarity;
    private int level = 1;

    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> description = new ArrayList<>();
        description.addAll(HasRarity.super.getExtraDescription());
        description.add("Уровень: §a" + level);

        return description;
    }
}

package dev.jhonnik.newyear.resource;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * A resource that has a rarity and a level, like the paint and the wrapping paper. The names of the fields in the
 * JSON are the same as they were in each of them, so nothing changes for the client.
 */
@Data
public abstract class LevelledRarityResource implements NewYearResourceObject, HasRarity, LevelledGameObject {

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;

    @SerializedName("display")
    private ItemDisplay display;
    @SerializedName("quantity")
    private BigNumber quantity;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("level")
    private int level = 1;

    @Override
    public Display getDisplay() {
        return display;
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> description = new ArrayList<>();
        description.addAll(HasRarity.super.getExtraDescription());
        description.add(SimulatorI18n.of(NewYearI18n.COMMON_LEVEL, level));

        return description;
    }

}

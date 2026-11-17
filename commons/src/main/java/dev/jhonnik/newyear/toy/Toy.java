package dev.jhonnik.newyear.toy;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Data
public class Toy implements IdentifiableGameObject, HasRarity, LevelledGameObject {

    public static final String TYPE = "toy";
    public static final String SECTION = "toys";

    @SerializedName("id")
    private UUID id;

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("display")
    private ModelDisplay display;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("level")
    private int level = 1;

    @SerializedName("weight")
    private double weight;
    @SerializedName("condition")
    private ToyCondition condition;

    @Override
    public String getDisplayNameColor() {
        return IdentifiableGameObject.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarity.super.getExtraDescription());
        extraDescription.add(SimulatorI18n.of(NewYearI18n.TOY_TOY_CONDITION, condition.getColor(), condition.getDisplayName()));
        extraDescription.add(SimulatorI18n.of(NewYearI18n.TOY_TOY_WEIGHT, String.format(Locale.US, "%.2f", weight)));
        extraDescription.add(SimulatorI18n.of(NewYearI18n.COMMON_LEVEL, level));

        return extraDescription;
    }
}

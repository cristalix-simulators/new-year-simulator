package dev.jhonnik.newyear.paper;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class Paper implements NewYearResourceObject, LevelledGameObject {

    public static final String TYPE = "paper";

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
    @SerializedName("level")
    private int level = 1;

    @Override
    public int getOrder() {
        return 4;
    }

    @Override
    public Display getDisplay() {
        return display;
    }

    @Override
    public List<String> getExtraDescription() {
        return Collections.singletonList("Уровень §a" + level);
    }
}

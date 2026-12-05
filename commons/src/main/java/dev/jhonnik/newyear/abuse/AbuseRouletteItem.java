package dev.jhonnik.newyear.abuse;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class AbuseRouletteItem implements GameObject, CountableItem {

    public static final String TYPE = "abuse-roulette";

    @SerializedName("quantity")
    private BigNumber quantity;
    @SerializedName("display")
    private TextureDisplay display;

    @Override
    public String getName() {
        return TYPE;
    }

    @Override
    public String getDisplayName() {
        return NewYearI18n.ABUSE_ITEM_NAME;
    }

    @Override
    public String getDescription() {
        return NewYearI18n.ABUSE_ITEM_DESCRIPTION;
    }
}

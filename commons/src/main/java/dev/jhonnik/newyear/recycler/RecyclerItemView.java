package dev.jhonnik.newyear.recycler;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class RecyclerItemView {

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("display")
    private Display display;
    @SerializedName("count")
    private BigNumber count;
    @SerializedName("level")
    private int level;
}
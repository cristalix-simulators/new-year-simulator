package dev.jhonnik.newyear.wrappingpaper.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.NoArgsConstructor;


@EqualsAndHashCode
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WrappingPaperCraftRecipeView {

    @SerializedName("result")
    private WrappingPaper result;

    @SerializedName("paint")
    private Paint paint;
    @SerializedName("paper")
    private Paper paper;

    @SerializedName("paintInInventory")
    private BigNumber paintInInventory;
    @SerializedName("paperInInventory")
    private BigNumber paperInInventory;

    @SerializedName("paintPerUnit")
    private int paintPerUnit;
    @SerializedName("paperPerUnit")
    private int paperPerUnit;

    @SerializedName("unitDurationMillis")
    private long unitDurationMillis;
}
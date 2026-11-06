package dev.jhonnik.newyear.wrappingpaper.menu;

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

    private WrappingPaper result;

    private Paint paint;
    private Paper paper;

    private BigNumber paintInInventory;
    private BigNumber paperInInventory;

    private int paintPerUnit;
    private int paperPerUnit;

    private long unitDurationMillis;
}
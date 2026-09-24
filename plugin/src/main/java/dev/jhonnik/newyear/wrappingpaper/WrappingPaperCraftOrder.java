package dev.jhonnik.newyear.wrappingpaper;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class WrappingPaperCraftOrder {

    private String resultName;
    private int level;
    private BigNumber remainingAmount = new BigNumber();
    private long unitDurationMillis;
}

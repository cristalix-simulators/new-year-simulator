package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WrappingPaperCraftOrderView {

    private WrappingPaper result;
    private BigNumber amount;
    private long unitDurationMillis;
    private boolean active;
}
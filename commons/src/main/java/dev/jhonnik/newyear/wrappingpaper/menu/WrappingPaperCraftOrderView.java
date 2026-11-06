package dev.jhonnik.newyear.wrappingpaper.menu;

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
public class WrappingPaperCraftOrderView {

    private WrappingPaper result;
    private BigNumber amount;
    private long unitDurationMillis;
    private boolean active;
}
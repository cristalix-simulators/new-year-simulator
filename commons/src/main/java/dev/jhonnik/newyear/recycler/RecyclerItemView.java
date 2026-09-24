package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class RecyclerItemView {

    private String name;
    private String displayName;
    private Display display;
    private BigNumber count;
    private int level;
}
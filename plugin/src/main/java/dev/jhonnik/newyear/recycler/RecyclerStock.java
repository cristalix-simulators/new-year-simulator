package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class RecyclerStock {
    private String inputName;
    private String outputName;
    private BigNumber remainingCount = new BigNumber();
    private long unitDurationMillis;
    private int inputLevel = 1;
    private int outputLevel = 1;
}
package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class RecyclerBarData implements VisualObjectData {

    public static final String TYPE = "recycler-bar";

    private UUID id;
    private String station;
    private String title;

    private double[] pos;
    private double[] rotation;
    private double[] size;

    private List<RecyclerItemView> stocks = new ArrayList<>();
    private RecyclerItemView currentInput;
    private RecyclerItemView currentOutput;

    private long activeStartedAt;
    private long activeFinishesAt;

    private long remainingMillis;
    private long snapshotAt;
    private BigNumber readyCount = new BigNumber();

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
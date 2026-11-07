package dev.jhonnik.newyear.recycler;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class RecyclerBarData implements VisualObjectData {

    public static final String TYPE = "recycler-bar";

    @SerializedName("id")
    private UUID id;
    @SerializedName("station")
    private String station;
    @SerializedName("title")
    private String title;

    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;
    @SerializedName("size")
    private double[] size;

    @SerializedName("stocks")
    private List<RecyclerItemView> stocks = new ArrayList<>();
    @SerializedName("currentInput")
    private RecyclerItemView currentInput;
    @SerializedName("currentOutput")
    private RecyclerItemView currentOutput;

    @SerializedName("activeStartedAt")
    private long activeStartedAt;
    @SerializedName("activeFinishesAt")
    private long activeFinishesAt;

    @SerializedName("remainingMillis")
    private long remainingMillis;
    @SerializedName("snapshotAt")
    private long snapshotAt;
    @SerializedName("readyCount")
    private BigNumber readyCount = BigNumber.ZERO;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
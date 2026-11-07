package dev.jhonnik.newyear.santa.visual;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.santa.SantaEventPhase;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SantaVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-santa";

    @SerializedName("id")
    private UUID id;
    @SerializedName("kind")
    private SantaVisualKind kind;
    @SerializedName("worldId")
    private String worldId;

    @SerializedName("dropId")
    private UUID dropId;

    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;

    @SerializedName("position")
    private double[] position;
    @SerializedName("targetPosition")
    private double[] targetPosition;
    @SerializedName("rotation")
    private double[] rotation;

    @SerializedName("pathPoints")
    private double[][] pathPoints;
    @SerializedName("pathProgress")
    private double pathProgress;

    @SerializedName("remainingMovementMillis")
    private long remainingMovementMillis;

    @SerializedName("modelScale")
    private double modelScale;
    @SerializedName("modelVisible")
    private boolean modelVisible;

    @SerializedName("phase")
    private SantaEventPhase phase;
    @SerializedName("progress")
    private int progress;
    @SerializedName("target")
    private int target;
    @SerializedName("progressOffsetY")
    private double progressOffsetY;

    @SerializedName("remainingPhaseMillis")
    private long remainingPhaseMillis;
    @SerializedName("phaseDurationMillis")
    private long phaseDurationMillis;

    @SerializedName("interactionDistance")
    private double interactionDistance;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
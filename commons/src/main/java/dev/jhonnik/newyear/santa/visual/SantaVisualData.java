package dev.jhonnik.newyear.santa.visual;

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

    private UUID id;
    private SantaVisualKind kind;
    private String worldId;

    private UUID dropId;

    private ModelDisplay modelDisplay;

    private double[] position;
    private double[] targetPosition;
    private double[] rotation;

    private double[][] pathPoints;
    private double pathProgress;

    private long remainingMovementMillis;

    private double modelScale;
    private boolean modelVisible;

    private SantaEventPhase phase;
    private int progress;
    private int target;
    private double progressOffsetY;

    private long remainingPhaseMillis;
    private long phaseDurationMillis;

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
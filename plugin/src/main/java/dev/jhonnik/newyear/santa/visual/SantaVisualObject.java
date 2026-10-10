package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.santa.SantaPath;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.UUID;

public final class SantaVisualObject extends WorldVisualObject {

    private SantaVisualData data;
    private long sampledAt;

    public SantaVisualObject(Location location, SantaVisualData data, UUID ownerId) {
        super(location);

        if (ownerId != null) {
            setVisibleWhenEmpty(false);
            getWhoCanView().add(ownerId);
        }

        applyData(data);
    }

    public boolean hasSameData(SantaVisualData updated) {
        updated.setId(getId());
        return data.equals(updated);
    }

    public void applyData(SantaVisualData updated) {
        updated.setId(getId());
        data = updated;
        sampledAt = System.currentTimeMillis();
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        long duration = data.getRemainingMovementMillis();

        long elapsed = Math.max(
                0,
                System.currentTimeMillis() - sampledAt
        );

        double fraction = duration > 0
                ? Math.min(1.0, (double) elapsed / duration)
                : 1.0;

        double[] position = data.getPosition().clone();
        double[] rotation = data.getRotation().clone();
        double pathProgress = data.getPathProgress();

        if (data.getPathPoints() != null) {
            pathProgress += (1 - pathProgress) * fraction;

            position = SantaPath.position(data.getPathPoints(), pathProgress);

            rotation[1] = SantaPath.yaw(data.getPathPoints(), pathProgress, (float) rotation[1]);
        } else if (duration > 0) {
            double[] target = data.getTargetPosition();

            for (int i = 0; i < 3; i++) {
                position[i] += (target[i] - position[i]) * fraction;
            }
        }

        return data.toBuilder()
                .position(position)
                .rotation(rotation)
                .pathProgress(pathProgress)
                .remainingMovementMillis(Math.max(0, duration - elapsed))
                .remainingPhaseMillis(Math.max(0, data.getRemainingPhaseMillis() - elapsed))
                .build();
    }
}

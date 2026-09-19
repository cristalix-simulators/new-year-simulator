package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.flower.visual.FlowerVisualObject;
import lombok.Getter;
import lombok.Setter;

@Getter
public class SpawnedFlower {

    private final FlowerPoint point;
    private final FlowerVisualObject visualObject;

    @Setter
    private FlowerDefinition definition;

    @Setter
    private boolean spawned;

    @Setter
    private long respawnAt;

    private double harvestProgressMillis;

    public SpawnedFlower(FlowerPoint point, FlowerVisualObject visualObject) {
        this.point = point;
        this.visualObject = visualObject;
    }

    public void addHarvestProgress(long elapsedMillis, double speedMultiplier) {
        if (elapsedMillis <= 0 || speedMultiplier <= 0) {
            return;
        }

        double requiredProgress = getRequiredHarvestProgressMillis();
        double addedProgress = elapsedMillis * speedMultiplier;

        harvestProgressMillis = Math.min(
                harvestProgressMillis + addedProgress,
                requiredProgress
        );

        updateVisualProgress();
    }

    public boolean isHarvestCompleted() {
        return harvestProgressMillis >= getRequiredHarvestProgressMillis();
    }

    public double getHarvestProgressRatio() {
        double requiredProgress = getRequiredHarvestProgressMillis();

        if (requiredProgress <= 0) {
            return 1;
        }

        return Math.min(1, harvestProgressMillis / requiredProgress);
    }

    public void resetHarvestProgress() {
        harvestProgressMillis = 0;
        updateVisualProgress();
    }

    private void updateVisualProgress() {
        visualObject.setHarvestProgress(getHarvestProgressRatio());
    }

    private long getRequiredHarvestProgressMillis() {
        if (definition == null || definition.getHarvestDuration() == null) {
            return 0;
        }

        return definition.getHarvestDuration().toMillis();
    }

    public long getHarvestDurationMillis() {
        if (definition == null || definition.getHarvestDuration() == null) {
            return 0L;
        }

        return definition.getHarvestDuration().toMillis();
    }
}
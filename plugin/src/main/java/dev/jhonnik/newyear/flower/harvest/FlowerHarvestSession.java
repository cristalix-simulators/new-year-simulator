package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import lombok.Getter;

import java.util.UUID;

@Getter
public class FlowerHarvestSession {

    private final UUID playerId;
    private final SpawnedFlower flower;
    private final double speedMultiplier;

    private long lastUpdatedAt;

    public FlowerHarvestSession(UUID playerId, SpawnedFlower flower, double speedMultiplier) {
        this.playerId = playerId;
        this.flower = flower;
        this.speedMultiplier = speedMultiplier;
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public long updateAndGetElapsedMillis(long now) {
        long elapsedMillis = Math.max(0L, now - lastUpdatedAt);
        lastUpdatedAt = now;

        return elapsedMillis;
    }
}

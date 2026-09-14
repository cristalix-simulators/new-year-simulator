package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import lombok.Getter;

import java.util.UUID;

@Getter
public class FlowerHarvestSession {

    private final UUID playerId;
    private final SpawnedFlower flower;
    private final long startedAt;
    private long lastUpdatedAt;
    private long lastVisualUpdateAt;

    public FlowerHarvestSession(UUID playerId, SpawnedFlower flower) {
        long now = System.currentTimeMillis();

        this.playerId = playerId;
        this.flower = flower;

        this.startedAt = now;
        this.lastUpdatedAt = now;
        this.lastVisualUpdateAt = now;
    }

    public boolean shouldUpdateVisual(long now, long intervalMillis) {
        if (now - lastVisualUpdateAt < intervalMillis) {
            return false;
        }

        lastVisualUpdateAt = now;
        return true;
    }

    public long updateAndGetElapsedMillis(long now) {
        long elapsedMillis = Math.max(0, now - lastUpdatedAt);

        lastUpdatedAt = now;

        return elapsedMillis;
    }
}

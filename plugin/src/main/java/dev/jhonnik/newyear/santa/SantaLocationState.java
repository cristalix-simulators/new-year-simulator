package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.santa.config.SantaEventConfig;
import dev.jhonnik.newyear.santa.config.SantaLocationDefinition;
import lombok.Getter;
import org.bukkit.Location;

import java.util.Objects;
import java.util.UUID;

@Getter
public final class SantaLocationState {

    private final String worldId;
    private final SantaEventConfig config;
    private final SantaLocationDefinition definition;

    private final Location bagLocation;
    private final Location firstCorner;
    private final Location secondCorner;

    private UUID cycleId = UUID.randomUUID();
    private SantaEventPhase phase = SantaEventPhase.COLLECTING;

    private int progress;
    private long phaseEndsAtMillis;

    public SantaLocationState(
            SantaEventConfig config,
            SantaLocationDefinition definition,
            Location bagLocation,
            Location firstCorner,
            Location secondCorner
    ) {
        this.config = Objects.requireNonNull(config);
        this.definition = Objects.requireNonNull(definition);
        this.worldId = definition.getWorldId();

        this.bagLocation = bagLocation.clone();
        this.firstCorner = firstCorner.clone();
        this.secondCorner = secondCorner.clone();
    }

    public int getTarget() {
        return definition.getTarget();
    }

    public double getProgressFraction() {
        return Math.min(1.0, (double) progress / getTarget());
    }

    public Location getBagLocation() {
        return bagLocation.clone();
    }

    public Location getFirstCorner() {
        return firstCorner.clone();
    }

    public Location getSecondCorner() {
        return secondCorner.clone();
    }

    void contribute(long now) {
        if (phase != SantaEventPhase.COLLECTING || progress >= getTarget()) {
            throw new IllegalStateException("Santa bag is not accepting gifts");
        }

        progress++;

        if (progress == getTarget()) {
            phase = SantaEventPhase.LAUNCHING;
            phaseEndsAtMillis = now + config.getBag().getLaunchDuration().toMillis();
        }
    }

    void startFlight(long now) {
        if (phase != SantaEventPhase.LAUNCHING) {
            throw new IllegalStateException("Santa event is not launching");
        }

        phase = SantaEventPhase.FLYING;
        phaseEndsAtMillis = now + config.getFlight().getDuration().toMillis();
    }
}

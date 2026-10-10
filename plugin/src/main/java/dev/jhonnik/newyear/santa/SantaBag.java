package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.santa.config.SantaEventConfig;
import dev.jhonnik.newyear.santa.config.SantaLocationDefinition;
import lombok.Getter;
import org.bukkit.Location;

@Getter
public final class SantaBag {

    private final SantaEventConfig config;
    private final SantaLocationDefinition definition;

    private final Location location;
    private final Location firstCorner;
    private final Location secondCorner;

    private SantaEventPhase phase = SantaEventPhase.COLLECTING;
    private int progress;
    private long phaseEndsAt;

    public SantaBag(
            SantaEventConfig config,
            SantaLocationDefinition definition,
            Location location,
            Location firstCorner,
            Location secondCorner
    ) {
        this.config = config;
        this.definition = definition;
        this.location = location.clone();
        this.firstCorner = firstCorner.clone();
        this.secondCorner = secondCorner.clone();
    }

    public String getWorldId() {
        return definition.getWorldId();
    }

    public int getTarget() {
        return definition.getTarget();
    }

    public double getProgressFraction() {
        return Math.min(1.0, (double) progress / getTarget());
    }

    public Location getLocation() {
        return location.clone();
    }

    public Location getFirstCorner() {
        return firstCorner.clone();
    }

    public Location getSecondCorner() {
        return secondCorner.clone();
    }

    void addGift(long now) {
        if (phase != SantaEventPhase.COLLECTING) {
            throw new IllegalStateException("Santa bag is not accepting gifts");
        }

        progress++;

        if (progress >= getTarget()) {
            startLaunching(now);
        }
    }

    void restoreProgress(int previousProgress, long now) {
        progress = Math.min(previousProgress, getTarget());

        if (progress >= getTarget()) {
            startLaunching(now);
        }
    }

    void startFlight(long now) {
        if (phase != SantaEventPhase.LAUNCHING) {
            throw new IllegalStateException("Santa bag is not launching");
        }

        phase = SantaEventPhase.FLYING;
        phaseEndsAt = now + config.getFlight().getDuration().toMillis();
    }

    private void startLaunching(long now) {
        phase = SantaEventPhase.LAUNCHING;
        phaseEndsAt = now + config.getBag().getLaunchDuration().toMillis();
    }

    void startCooldown(long now) {
        if (phase != SantaEventPhase.FLYING) {
            throw new IllegalStateException("Santa bag is not flying");
        }

        phase = SantaEventPhase.COOLDOWN;
        phaseEndsAt = now + config.getBag().getRespawnDelay().toMillis();
    }
}
package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.santa.config.SantaEventConfig;
import dev.jhonnik.newyear.santa.config.SantaLocationDefinition;
import lombok.Getter;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Getter
public final class SantaBag {

    private final SantaEventConfig config;
    private final SantaLocationDefinition definition;

    private final Location location;
    private final Location firstCorner;
    private final Location secondCorner;
    private final Map<UUID, Integer> contributionPoints = new HashMap<>();

    private SantaEventPhase phase = SantaEventPhase.COLLECTING;
    private int target;
    private int progress;
    private long phaseEndsAt;

    public SantaBag(
            SantaEventConfig config,
            SantaLocationDefinition definition,
            Location location,
            Location firstCorner,
            Location secondCorner,
            int target
    ) {
        this.config = config;
        this.definition = definition;
        this.location = location.clone();
        this.firstCorner = firstCorner.clone();
        this.secondCorner = secondCorner.clone();
        this.target = target;
    }

    public String getWorldId() {
        return definition.getWorldId();
    }

    void updateTarget(int target, long now) {
        this.target = Math.max(progress, target);
        if (progress >= this.target) {
            startLaunching(now);
        }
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

    void addGift(UUID contributor, int points, long now) {
        if (phase != SantaEventPhase.COLLECTING) {
            throw new IllegalStateException("Santa bag is not accepting gifts");
        }

        int credited = Math.min(points, target - progress);
        progress += credited;
        if (credited > 0) {
            contributionPoints.merge(contributor, credited, Integer::sum);
        }

        if (progress >= getTarget()) {
            startLaunching(now);
        }
    }

    void restoreProgress(SantaBag previous, long now) {
        progress = previous.progress;
        contributionPoints.putAll(previous.contributionPoints);
        updateTarget(target, now);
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

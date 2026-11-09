package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.santa.config.SantaDropConfig;
import dev.jhonnik.newyear.santa.config.SantaRewardPoolDefinition;
import dev.jhonnik.newyear.santa.config.SantaRollConfig;
import lombok.Getter;
import org.bukkit.Location;

import java.util.UUID;

@Getter
public class SantaDrop {

    private final UUID id = UUID.randomUUID();
    private final UUID ownerId;
    private final String worldId;

    private final SantaDropConfig config;
    private final SantaRollConfig rollConfig;
    private final SantaRewardPoolDefinition rewardPool;

    private final Location startLocation;
    private final Location landingLocation;

    private final long spawnedAt;
    private final long landsAt;
    private final long expiresAt;
    private boolean claimStarted;

    public void startClaim() {
        claimStarted = true;
    }

    public SantaDrop(
            UUID ownerId,
            SantaBag bag,
            Location startLocation,
            Location landingLocation,
            long now
    ) {
        this.ownerId = ownerId;
        this.worldId = bag.getWorldId();

        this.config = bag.getConfig().getDrops();
        this.rollConfig = bag.getConfig().getRoll();
        this.rewardPool = bag.getConfig().getRewardPools().get(bag.getDefinition().getRewardPool());

        this.startLocation = startLocation.clone();
        this.landingLocation = landingLocation.clone();

        spawnedAt = now;
        landsAt = now + config.getFallDuration().toMillis();
        expiresAt = landsAt + config.getLifetime().toMillis();
    }

    public Location getStartLocation() {
        return startLocation.clone();
    }

    public Location getLandingLocation() {
        return landingLocation.clone();
    }

    public boolean isLanded(long now) {
        return now >= landsAt;
    }

    public boolean isExpired(long now) {
        return !claimStarted && now >= expiresAt;
    }
}

package dev.jhonnik.newyear.gift.delivery;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.util.Vector;

import java.util.UUID;

@Getter
public final class GiftFlight {

    private final UUID attemptId;
    private final UUID giftId;
    private final UUID worldId;

    private final double originX;
    private final double originY;
    private final double originZ;

    private final double velocityX;
    private final double velocityY;
    private final double velocityZ;

    private final double gravity;
    private final int maxFlightTicks;

    private final double hitRadius;
    private final double perfectRadius;

    private int ageTicks;

    public GiftFlight(
            UUID attemptId,
            UUID giftId,
            Location origin,
            Vector velocity,
            GiftThrowSettings settings,
            double hitRadius,
            double perfectRadius
    ) {
        this.attemptId = attemptId;
        this.giftId = giftId;
        this.worldId = origin.getWorld().getUID();

        this.originX = origin.getX();
        this.originY = origin.getY();
        this.originZ = origin.getZ();

        this.velocityX = velocity.getX();
        this.velocityY = velocity.getY();
        this.velocityZ = velocity.getZ();

        this.gravity = settings.getGravity();
        this.maxFlightTicks = settings.getMaxFlightTicks();

        this.hitRadius = hitRadius;
        this.perfectRadius = perfectRadius;
    }

    public void advance() {
        ageTicks++;
    }

    public boolean isExpired() {
        return ageTicks >= maxFlightTicks;
    }

    public double xAt(double ticks) {
        return GiftThrowMath.position(originX, velocityX, ticks);
    }

    public double yAt(double ticks) {
        return GiftThrowMath.positionY(
                originY,
                velocityY,
                gravity,
                ticks
        );
    }

    public double zAt(double ticks) {
        return GiftThrowMath.position(originZ, velocityZ, ticks);
    }
}
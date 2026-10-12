package dev.jhonnik.newyear.gift.delivery;

import net.minecraft.server.v1_12_R1.MovingObjectPosition;
import net.minecraft.server.v1_12_R1.Vec3D;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;

public final class GiftThrowCollisionService {

    private static final double MAX_SEGMENT_LENGTH = 0.2;
    private static final int MIN_SEGMENTS = 4;

    public Collision findCollision(World world, GiftFlight flight, double fromTicks, double toTicks) {
        if (toTicks <= fromTicks) {
            return null;
        }

        double dx = flight.xAt(toTicks) - flight.xAt(fromTicks);
        double dz = flight.zAt(toTicks) - flight.zAt(fromTicks);

        double fromVelocityY = flight.getVelocityY() - flight.getGravity() * fromTicks;

        double toVelocityY = flight.getVelocityY() - flight.getGravity() * toTicks;

        double maxVelocityY = Math.max(Math.abs(fromVelocityY), Math.abs(toVelocityY));

        double maxDy = maxVelocityY * (toTicks - fromTicks);

        double lengthBound = Math.sqrt(dx * dx + maxDy * maxDy + dz * dz);

        int segments = Math.max(MIN_SEGMENTS, (int) Math.ceil(lengthBound / MAX_SEGMENT_LENGTH));

        Vec3D previous = pointAt(flight, fromTicks);

        for (int index = 1; index <= segments; index++) {
            double ticks = fromTicks + (toTicks - fromTicks) * index / segments;

            Vec3D next = pointAt(flight, ticks);

            MovingObjectPosition hit = ((CraftWorld) world)
                    .getHandle()
                    .rayTrace(
                            previous,
                            next,
                            false,
                            true,
                            false
                    );

            if (hit != null && hit.pos != null) {
                double segmentStartTicks = fromTicks + (toTicks - fromTicks) * (index - 1) / segments;

                double segmentLength = distance(previous, next);
                double hitDistance = distance(previous, hit.pos);

                double fraction = segmentLength > 0 ? Math.min(1.0, hitDistance / segmentLength) : 0.0;

                double hitTicks = segmentStartTicks + (ticks - segmentStartTicks) * fraction;

                return new Collision(
                        hitTicks,
                        hit.pos.x,
                        hit.pos.y,
                        hit.pos.z
                );
            }

            previous = next;
        }

        return null;
    }

    private Vec3D pointAt(GiftFlight flight, double ticks) {
        return new Vec3D(
                flight.xAt(ticks),
                flight.yAt(ticks),
                flight.zAt(ticks)
        );
    }

    private double distance(Vec3D first, Vec3D second) {
        double dx = second.x - first.x;
        double dy = second.y - first.y;
        double dz = second.z - first.z;

        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public record Collision(
            double ticks,
            double x,
            double y,
            double z
    ) {
    }
}
package dev.jhonnik.newyear.event.sumo;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import ru.cristalix.core.worldborder.IWorldBorder;
import ru.cristalix.core.worldborder.PacketWorldBorder;

/**
 * The square wall around the play zone of the snow sumo, which closes in during a round. The clients draw it as a world
 * border and do not let a player walk through it. It moves in straight segments that both sides count in the same way,
 * so a packet is needed only when a segment starts.
 *
 * <p>A client lets a player that the moving wall has passed walk on freely, so such a player is thrown back in.
 */
public class SnowSumoBarrier {

    private static final double PUSH_SPEED = 0.45;
    private static final double PUSH_LIFT = 0.2;
    /**
     * A player this far beyond the wall is put back instead of pushed.
     */
    private static final double TELEPORT_DEPTH = 2;
    private static final double TELEPORT_INSET = 1;

    private final Location center;
    private final IWorldBorder border = new PacketWorldBorder();

    private double from;
    private double to;
    private long start;
    private long end;

    public SnowSumoBarrier(Location center) {
        this.center = center.clone();
        border.setCenterX(center.getX());
        border.setCenterZ(center.getZ());
    }

    /**
     * Puts the wall at this distance from the center at once.
     */
    public void reset(double radius, Iterable<Player> viewers) {
        from = radius;
        to = radius;
        start = 0;
        end = 0;
        viewers.forEach(this::show);
    }

    /**
     * Moves the wall from where it is now to the radius over the time.
     */
    public void shrinkTo(double radius, long now, long durationMillis, Iterable<Player> viewers) {
        from = radius(now);
        to = radius;
        start = now;
        end = now + durationMillis;
        viewers.forEach(this::show);
    }

    /**
     * Sends the wall to a player as it is now, with the rest of its movement. The initialize action of the border is
     * not used: it also sends a size limit of the world that the border leaves at zero.
     */
    public void show(Player player) {
        long now = System.currentTimeMillis();
        border.setCenter(player);
        border.setCurrentDiameter(radius(now) * 2);
        border.setNewDiameter(to * 2);
        if (now < end) {
            border.setSpeed(end - now);
            border.lerpSize(player);
        } else {
            border.setSize(player);
        }
    }

    /**
     * The distance from the center to a side of the wall.
     */
    public double radius(long now) {
        if (now >= end) {
            return to;
        }
        return from + (to - from) * (now - start) / (end - start);
    }

    public boolean isMoving(long now) {
        return now < end;
    }

    public boolean contains(Location location, long now) {
        return depth(location, radius(now)) <= 0;
    }

    /**
     * Throws a player who is beyond the wall back inside.
     */
    public void holdInside(Player player, long now) {
        Location at = player.getLocation();
        double radius = radius(now);
        double depth = depth(at, radius);
        if (depth <= 0) {
            return;
        }

        double dx = at.getX() - center.getX();
        double dz = at.getZ() - center.getZ();
        if (depth > TELEPORT_DEPTH) {
            double limit = Math.max(0, radius - TELEPORT_INSET);
            at.setX(center.getX() + Math.max(-limit, Math.min(limit, dx)));
            at.setZ(center.getZ() + Math.max(-limit, Math.min(limit, dz)));
            player.teleport(at);
            return;
        }
        player.setVelocity(new Vector(
                Math.abs(dx) > radius ? -Math.signum(dx) * PUSH_SPEED : 0,
                PUSH_LIFT,
                Math.abs(dz) > radius ? -Math.signum(dz) * PUSH_SPEED : 0));
    }

    private double depth(Location location, double radius) {
        return Math.max(Math.abs(location.getX() - center.getX()), Math.abs(location.getZ() - center.getZ())) - radius;
    }

}

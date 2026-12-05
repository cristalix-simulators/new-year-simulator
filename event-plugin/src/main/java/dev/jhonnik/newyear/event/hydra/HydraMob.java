package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ru.cristalix.core.util.UtilEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * The hydra as the game knows it: invisible mobs with the hitboxes of its body and heads, which turn with it. The model
 * is drawn by the clients, see {@link FrostHydraPayload#BOSS}.
 */
final class HydraMob {

    /**
     * The mobs are not moved for a turn smaller than this, in degrees.
     */
    private static final float MIN_TURN = 0.5f;

    /**
     * @param offset where the middle of the bottom of the box is: left, up and forward of the hydra point
     */
    private record Part(Pig entity, List<Double> offset, double halfWidth, double height) {

        private boolean contains(double x, double y, double z) {
            Location at = entity.getLocation();
            return Math.abs(x - at.getX()) <= halfWidth && Math.abs(z - at.getZ()) <= halfWidth
                    && y >= at.getY() && y <= at.getY() + height;
        }
    }

    private final FrostHydraMap arena;
    private final List<Part> parts = new ArrayList<>();
    private float yaw;

    HydraMob(FrostHydraMap arena, FrostHydraConfig.Boss settings, float yaw) {
        this.arena = arena;
        this.yaw = yaw;
        add(List.of(0.0, 0.0, settings.getHitboxForward()), settings.getHitboxRadius(), settings.getHitboxHeight());
        double head = settings.getHeadHitRadius();
        for (List<Double> at : List.of(settings.getLeftHeadRest(), settings.getMidHeadRest(),
                settings.getRightHeadRest())) {
            add(List.of(at.get(0), at.get(1) - head, at.get(2)), head, head * 2);
        }
    }

    private Location place(List<Double> offset) {
        Location at = arena.relative(yaw, offset.get(0), offset.get(1), offset.get(2));
        at.setYaw(yaw);
        return at;
    }

    private void add(List<Double> offset, double halfWidth, double height) {
        Location at = place(offset);
        Pig entity = at.getWorld().spawn(at, Pig.class);
        entity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
        entity.setAI(false);
        entity.setGravity(false);
        entity.setSilent(true);
        entity.setRemoveWhenFarAway(false);
        UtilEntity.setHitboxSize(entity, (float) (halfWidth * 2), (float) height);
        parts.add(new Part(entity, offset, halfWidth, height));
    }

    void turn(float target) {
        if (Math.abs(target - yaw) < MIN_TURN) {
            return;
        }
        yaw = target;
        parts.forEach(part -> part.entity().teleport(place(part.offset())));
    }

    boolean is(Entity entity) {
        return parts.stream().anyMatch(part -> part.entity().getUniqueId().equals(entity.getUniqueId()));
    }

    boolean contains(double x, double y, double z) {
        return parts.stream().anyMatch(part -> part.contains(x, y, z));
    }

    void remove() {
        parts.forEach(part -> part.entity().remove());
        parts.clear();
    }

}

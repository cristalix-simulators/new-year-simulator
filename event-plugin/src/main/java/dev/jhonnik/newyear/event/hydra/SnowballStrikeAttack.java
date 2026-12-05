package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A big snowball from one of the heads: the left one at the player the hydra is after, the right one at the farthest, the middle one
 * into the thickest group. The hydra turns after its target and the ring follows it, then both stop and the snowball
 * flies there.
 */
final class SnowballStrikeAttack extends HydraAttack {

    private static final int LOCK_TICK = 38;
    private static final int LAUNCH_TICK = 47;
    private static final int FLIGHT_TICKS = 9;
    private static final double ARC = 3;
    private static final double GROUP_RADIUS = 4;
    private static final float TURN = 7;

    private final HydraHead head;
    private Location target;
    /**
     * In later phases more snowballs go for other players at the same time.
     */
    private final List<UUID> others = new ArrayList<>();
    private final List<Location> extra = new ArrayList<>();
    /**
     * The zones that follow the players while the head aims, by player.
     */
    private final Map<UUID, Integer> aims = new HashMap<>();

    SnowballStrikeAttack(FrostHydraFight fight, HydraHead head) {
        super(fight);
        this.head = head;
    }

    @Override
    String animation() {
        return switch (head) {
            case LEFT -> "leftatomic";
            case MID -> "midatomic";
            case RIGHT -> "rightatomic";
        };
    }

    @Override
    int duration() {
        return head == HydraHead.MID ? 60 : 66;
    }

    @Override
    Interrupt interrupt() {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        return new Interrupt(10, LAUNCH_TICK - 1, settings.getSnowballInterruptHits(), settings.getSnowballStun(), 0);
    }

    @Override
    void start() {
        hunt(pick(fight.targets()));
        Fighter main = victim();
        target = fight.arena().floor(main.player().getLocation());
        fight.storm().randomTargets(fight.targets().size()).stream()
                .filter(fighter -> fighter != main)
                .limit((fight.phase() - 1L) * fight.storm().volley())
                .forEach(fighter -> others.add(fighter.getId()));
    }

    @Override
    Look look(int time) {
        return time < LOCK_TICK ? new Look(target, 0, TURN) : null;
    }

    private Fighter pick(List<Fighter> targets) {
        Location hydra = fight.arena().getHydra();
        return switch (head) {
            case LEFT -> fight.aggro().victim();
            case RIGHT -> targets.stream()
                    .max(Comparator.comparingDouble(f -> FrostHydraMap.flatDistance(hydra, f.player().getLocation())))
                    .orElseThrow();
            case MID -> targets.stream()
                    .max(Comparator.comparingLong(f -> neighbours(f.player(), targets)))
                    .orElseThrow();
        };
    }

    private static long neighbours(Player of, List<Fighter> targets) {
        return targets.stream()
                .filter(f -> FrostHydraMap.flatDistance(of.getLocation(), f.player().getLocation()) <= GROUP_RADIUS)
                .count();
    }

    @Override
    void tick(int time) {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        double radius = settings.getSnowball().getSize();
        if (time < LOCK_TICK) {
            Fighter victim = victim();
            if (victim != null) {
                target = fight.arena().floor(victim.player().getLocation());
            }
            followAims(victim, radius, LOCK_TICK - time);
        } else if (time == LOCK_TICK) {
            int flight = LAUNCH_TICK + FLIGHT_TICKS - LOCK_TICK;
            Fighter victim = victim();
            if (victim != null) {
                target = fight.lead(victim, flight);
            }
            extra.clear();
            others().forEach(other -> extra.add(fight.lead(other, flight)));
            aims.values().forEach(fight.zones()::remove);
            aims.clear();
            warning(fight.zones().blastCircle(target, radius, flight));
            extra.forEach(place -> warning(fight.zones().blastCircle(place, radius, flight)));
            fight.fx().sound(target, Sound.BLOCK_NOTE_PLING, 1.5f, 0.6f);
        } else if (time == LAUNCH_TICK) {
            fight.fx().sound(fight.head(head), Sound.ENTITY_SNOWMAN_SHOOT, 3f, 0.5f);
            launch(target);
            extra.forEach(this::launch);
        }
    }

    /**
     * Keeps one following zone on everybody the head aims at: the target can change while it aims.
     */
    private void followAims(Fighter victim, double radius, int ticks) {
        Map<UUID, Fighter> aimed = new HashMap<>();
        if (victim != null) {
            aimed.put(victim.getId(), victim);
        }
        others().forEach(other -> aimed.put(other.getId(), other));
        aims.entrySet().removeIf(entry -> {
            boolean gone = !aimed.containsKey(entry.getKey());
            if (gone) {
                fight.zones().remove(entry.getValue());
            }
            return gone;
        });
        aimed.forEach((id, fighter) -> aims.computeIfAbsent(id, key -> {
            int zone = fight.zones().aimAt(fighter.player(), radius, ticks);
            warning(zone);
            return zone;
        }));
    }

    private List<Fighter> others() {
        return fight.targets().stream().filter(fighter -> others.contains(fighter.getId())).toList();
    }

    private void launch(Location place) {
        fight.projectiles().fly(Material.SNOW_BLOCK, fight.head(head), place, FLIGHT_TICKS, ARC, () -> hit(place));
    }

    private void hit(Location place) {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        double radius = settings.getSnowball().getSize();
        fight.fx().burst(WadaParticle.EXPLOSION, place.clone().add(0, 0.5, 0), 4, 1.5);
        fight.fx().burst(WadaParticle.SNOW, place.clone().add(0, 0.5, 0), 60, radius);
        fight.fx().sound(place, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.9f);
        for (Fighter fighter : fight.exposedIn(place, radius)) {
            Player player = fighter.player();
            Vector push = player.getLocation().toVector().subtract(place.toVector()).setY(0);
            if (push.lengthSquared() < 1.0E-4) {
                push = fight.forward();
            }
            player.setVelocity(push.normalize().multiply(settings.getSnowballKnockback())
                    .setY(settings.getSnowballLift()));
            fight.frost().add(fighter, settings.getSnowball().getFrost());
        }
        fight.hazards().drift(place, settings.getDriftRadius(), FrostHydraFight.ticks(settings.getDriftDuration()));
    }

}

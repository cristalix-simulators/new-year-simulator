package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.reactiveprogress.data.type.WorldReactiveProgress;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The snowmen and the elves of the hydra. They are fake models that the server moves itself, snowballs break them: a
 * snowman blows up without harm when it is shot down. When it gets to a player it stops, shows where it will blow up and
 * a moment later does, with frostbite.
 */
final class HydraMinions {

    private static final double TOUCH_RADIUS = 1.4;
    /**
     * An elf does not move while it is this close to the distance it likes.
     */
    private static final double KEEP_SLACK = 0.5;
    private static final int SHARD_FLIGHT_TICKS = 12;
    private static final double SHARD_HIT_RADIUS = 1.4;
    private static final double SHARD_ARC = 1.5;
    private static final double BAR_OFFSET = 0.4;
    private static final int BAR_PERIOD = 2;
    /**
     * A snowman that has just landed waits this long before it rolls.
     */
    private static final int WAKE_TICKS = 20;
    private static final int FUSE_TICKS = 18;
    /**
     * Turns tried when the straight way is blocked, in degrees.
     */
    private static final double[] DETOURS = {0, 50, 90, -50, -90};

    private final class Minion implements HydraTarget {

        private final boolean elf;
        private final FrostHydraEntity model;
        private final WorldReactiveProgress health;
        private final long born = fight.now();
        private int hits;
        private long nextThrow;
        /**
         * When a snowman that has stopped blows up, 0 while it rolls, and the zone that shows it.
         */
        private long blowsAt;
        private int fuse;
        /**
         * The side an obstacle is gone round on.
         */
        private int side = 1;

        private Minion(boolean elf, FrostHydraConfig.Minion settings, Location at) {
            this.elf = elf;
            this.model = new FrostHydraEntity(settings.getModel(), at, settings.getModel().getAnimation(),
                    fight::isViewer);
            this.health = fight.fx().bar(above(at, settings), 1, Palette.RED);
            this.nextThrow = born + FrostHydraFight.ticks(fight.config().getAttacks().getElfThrowInterval());
        }

        @Override
        public boolean contains(double x, double y, double z) {
            Location at = model.getLocation();
            FrostHydraConfig.Minion settings = settings(elf);
            return y >= at.getY() - 0.3 && y <= at.getY() + settings.getHitHeight()
                    && Math.hypot(x - at.getX(), z - at.getZ()) <= settings.getHitRadius();
        }

        @Override
        public void hit(Fighter by) {
            if (!minions.contains(this)) {
                return;
            }
            hits++;
            FrostHydraConfig.Minion settings = settings(elf);
            fight.fx().burst(WadaParticle.POOF, model.getLocation().add(0, 1, 0), 4, 0.3);
            fight.fx().setBar(health, Math.max(0, 1 - (double) hits / settings.getHits()));
            Player player = by.player();
            if (player != null) {
                player.playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 0.5f, 1.2f);
            }
            if (hits < settings.getHits()) {
                return;
            }
            by.addScore(fight.config().getScore().getMinionKill(), fight.now());
            fight.hudChanged(by);
            if (!elf) {
                blast(model.getLocation(), fight.config().getAttacks().getSnowman().getSize());
            }
            remove(this);
        }
    }

    private static Location above(Location at, FrostHydraConfig.Minion settings) {
        return at.clone().add(0, settings.getHitHeight() + BAR_OFFSET, 0);
    }

    private final FrostHydraFight fight;
    private final List<Minion> minions = new ArrayList<>();

    HydraMinions(FrostHydraFight fight) {
        this.fight = fight;
    }

    private FrostHydraConfig.Minion settings(boolean elf) {
        return elf ? fight.config().getAttacks().getElfMinion() : fight.config().getAttacks().getSnowmanMinion();
    }

    List<FrostHydraPayload.Mark> marks() {
        return minions.stream()
                .map(minion -> HydraMarks.of(minion.elf ? FrostHydraPayload.MARK_ELF
                        : FrostHydraPayload.MARK_SNOWMAN, minion.model.getLocation()))
                .toList();
    }

    List<HydraTarget> targets() {
        return new ArrayList<>(minions);
    }

    int snowmen() {
        return (int) minions.stream().filter(minion -> !minion.elf).count();
    }

    /**
     * While an elf lives, the hydra is shielded.
     */
    boolean hasElves() {
        return minions.stream().anyMatch(minion -> minion.elf);
    }

    void spawn(boolean elf, Location at) {
        FrostHydraConfig.Minion settings = settings(elf);
        minions.add(new Minion(elf, settings, at));
        fight.fx().burst(WadaParticle.SNOW, at.clone().add(0, 1, 0), 20, 0.8);
    }

    private void blast(Location center, double radius) {
        fight.fx().burst(WadaParticle.EXPLOSION, center.clone().add(0, 1, 0), 3, 1);
        fight.fx().burst(WadaParticle.SNOW, center.clone().add(0, 1, 0), 40, radius);
        fight.fx().sound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 1.3f);
    }

    private void discard(Minion minion) {
        minions.remove(minion);
        fight.zones().remove(minion.fuse);
        fight.fx().removeBar(minion.health);
        minion.model.remove();
    }

    private void remove(Minion minion) {
        fight.fx().burst(WadaParticle.SHATTER, minion.model.getLocation().add(0, 1, 0), 16, 0.7);
        fight.fx().sound(minion.model.getLocation(), Sound.BLOCK_SNOW_BREAK, 1.5f, 0.8f);
        discard(minion);
        if (minion.elf && !hasElves()) {
            fight.toast(ArenaPayload.STYLE_GOOD, fight.config().getMessages().getShieldDown());
        }
    }

    /**
     * Every tick.
     */
    void tick() {
        for (Minion minion : new ArrayList<>(minions)) {
            if (minion.elf) {
                tickElf(minion);
            } else {
                tickSnowman(minion);
            }
            if (fight.now() % BAR_PERIOD == 0 && minions.contains(minion)) {
                fight.fx().moveBar(minion.health, above(minion.model.getLocation(), settings(minion.elf)));
            }
        }
    }

    private Fighter nearest(Location from) {
        return fight.targets().stream()
                .min(Comparator.comparingDouble(
                        fighter -> FrostHydraMap.flatDistance(from, fighter.player().getLocation())))
                .orElse(null);
    }

    private void walk(Minion minion, Location toward, double sign) {
        Location at = minion.model.getLocation();
        double dx = toward.getX() - at.getX();
        double dz = toward.getZ() - at.getZ();
        double length = Math.hypot(dx, dz);
        if (length < 0.01) {
            return;
        }
        double speed = settings(minion.elf).getSpeed() * sign;
        Vector way = new Vector(dx / length * speed, 0, dz / length * speed);
        for (double detour : DETOURS) {
            Vector turned = turn(way, detour * minion.side);
            Location next = fight.arena().step(at, at.getX() + turned.getX(), at.getZ() + turned.getZ());
            if (next == null) {
                continue;
            }
            if (detour < 0) {
                minion.side = -minion.side;
            }
            minion.model.moveTo(next);
            return;
        }
    }

    private static Vector turn(Vector way, double degrees) {
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vector(way.getX() * cos - way.getZ() * sin, 0, way.getX() * sin + way.getZ() * cos);
    }

    private void tickSnowman(Minion minion) {
        if (fight.now() - minion.born < WAKE_TICKS) {
            return;
        }
        FrostHydraConfig.Strike strike = fight.config().getAttacks().getSnowman();
        if (minion.blowsAt == 0) {
            Location at = minion.model.getLocation();
            Fighter nearest = nearest(at);
            Player target = nearest == null ? null : nearest.player();
            if (target != null) {
                walk(minion, target.getLocation(), 1);
            }
            Location here = minion.model.getLocation();
            boolean touched = target != null
                    && FrostHydraMap.flatDistance(here, target.getLocation()) <= TOUCH_RADIUS;
            if (touched || fight.now() - minion.born >= FrostHydraFight.ticks(settings(false).getLifetime())) {
                minion.blowsAt = fight.now() + FUSE_TICKS;
                minion.fuse = fight.zones().blastCircle(here, strike.getSize(), FUSE_TICKS);
                fight.fx().sound(here, Sound.ENTITY_CREEPER_PRIMED, 1.5f, 1.2f);
            }
            return;
        }
        if (fight.now() < minion.blowsAt) {
            return;
        }

        Location center = minion.model.getLocation();
        discard(minion);
        blast(center, strike.getSize());
        fight.blastCircle(center, strike.getSize(), strike.getFrost());
    }

    private void tickElf(Minion elf) {
        Location at = elf.model.getLocation();
        Fighter victim = nearest(at);
        if (victim == null) {
            return;
        }
        Location target = victim.player().getLocation();
        double keep = fight.config().getAttacks().getElfKeepDistance();
        double distance = FrostHydraMap.flatDistance(at, target);
        if (Math.abs(distance - keep) > KEEP_SLACK) {
            walk(elf, target, distance > keep ? 1 : -1);
        }
        // An elf looks at its player even when it backs away from them.
        Location here = elf.model.getLocation();
        elf.model.face((float) Math.toDegrees(Math.atan2(here.getX() - target.getX(), target.getZ() - here.getZ())));

        if (fight.now() < elf.nextThrow) {
            return;
        }
        elf.nextThrow = fight.now() + FrostHydraFight.ticks(fight.config().getAttacks().getElfThrowInterval());
        Location aim = fight.lead(victim, SHARD_FLIGHT_TICKS / 2);
        fight.zones().strikeCircle(aim, SHARD_HIT_RADIUS, SHARD_FLIGHT_TICKS);
        fight.projectiles().fly(Material.ICE, here.clone().add(0, 0.6, 0), aim.clone().add(0, 0.8, 0),
                SHARD_FLIGHT_TICKS, SHARD_ARC, () -> {
                    // The shard flies to a place, so it can be dodged.
                    fight.fx().burst(WadaParticle.SHATTER, aim.clone().add(0, 0.8, 0), 8, 0.4);
                    for (Fighter fighter : fight.targetsIn(aim, SHARD_HIT_RADIUS)) {
                        fight.frost().add(fighter, fight.config().getAttacks().getElfShardFrost());
                    }
                });
    }

    void clear() {
        new ArrayList<>(minions).forEach(this::discard);
    }

}

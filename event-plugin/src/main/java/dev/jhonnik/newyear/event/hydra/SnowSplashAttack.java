package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * All heads at once spit snow over the arena: a ball at every player and more around, each bursts and catches everybody
 * near. Later phases scatter more of them.
 */
final class SnowSplashAttack extends HydraAttack {

    private static final int LOCK_TICK = 32;
    private static final int LAUNCH_TICK = 47;
    private static final int FLIGHT_TICKS = 12;
    private static final double ARC = 6;
    private static final double MIN_SCATTER_DISTANCE = 7;
    private static final double SCATTER_SPREAD = 80;
    private static final float TURN = 8;

    private final List<Location> places = new ArrayList<>();

    SnowSplashAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "midatomic";
    }

    @Override
    int duration() {
        return 64;
    }

    @Override
    void start() {
        double radius = fight.config().getAttacks().getSplash().getSize();
        fight.targets().forEach(fighter -> warning(fight.zones().aimAt(fighter.player(), radius, LOCK_TICK)));
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return time < LOCK_TICK && middle != null ? new Look(middle, 0, TURN) : null;
    }

    @Override
    void tick(int time) {
        if (time == LOCK_TICK) {
            aim(fight.config().getAttacks().getSplash().getSize());
        } else if (time == LAUNCH_TICK) {
            HydraHead[] heads = HydraHead.values();
            for (int i = 0; i < places.size(); i++) {
                Location place = places.get(i);
                fight.projectiles().fly(Material.SNOW_BLOCK, fight.head(heads[i % heads.length]), place,
                        FLIGHT_TICKS, ARC, () -> burst(place));
            }
            fight.fx().sound(fight.head(HydraHead.MID), Sound.ENTITY_SNOWMAN_SHOOT, 3f, 0.4f);
        }
    }

    /**
     * Fixes the places of all balls and warns about them.
     */
    private void aim(double radius) {
        int flight = LAUNCH_TICK + FLIGHT_TICKS - LOCK_TICK;
        fight.targets().forEach(fighter -> places.add(fight.lead(fighter, flight)));
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        for (int i = 0; i < settings.getSplashScatter() * fight.phase(); i++) {
            places.add(fight.arena().randomPoint(MIN_SCATTER_DISTANCE, fight.config().getArenaRadius(), fight.yaw(),
                    SCATTER_SPREAD));
        }
        places.forEach(place -> warning(fight.zones().blastCircle(place, radius, flight)));
        fight.fx().sound(fight.head(HydraHead.MID), Sound.BLOCK_NOTE_PLING, 2f, 0.5f);
    }

    private void burst(Location place) {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        double radius = settings.getSplash().getSize();
        fight.fx().burst(WadaParticle.EXPLOSION, place.clone().add(0, 0.5, 0), 2, 1);
        fight.fx().burst(WadaParticle.SNOW, place.clone().add(0, 0.5, 0), 30, radius);
        fight.fx().sound(place, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.2f);
        for (Fighter fighter : fight.exposedIn(place, radius)) {
            Player player = fighter.player();
            Vector push = player.getLocation().toVector().subtract(place.toVector()).setY(0);
            if (push.lengthSquared() < 1.0E-4) {
                push = fight.forward();
            }
            player.setVelocity(push.normalize().multiply(settings.getSnowballKnockback())
                    .setY(settings.getSnowballLift()));
            fight.frost().add(fighter, settings.getSplash().getFrost());
        }
    }

}

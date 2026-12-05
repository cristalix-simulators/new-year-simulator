package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Shockwaves, which a wall holds off too: rings that run over the floor away from the hydra. Whoever stands where a ring passes is hit, a jump goes
 * over it.
 */
final class HydraWaves {

    private static final double START_RADIUS = 5;
    private static final double HIT_LIFT = 0.5;

    private static final class Wave {

        private double radius = START_RADIUS;
        private final Set<UUID> passed = new HashSet<>();
    }

    private final FrostHydraFight fight;
    private final List<Wave> waves = new ArrayList<>();

    HydraWaves(FrostHydraFight fight) {
        this.fight = fight;
    }

    private Location center() {
        Location center = fight.arena().getHydra();
        center.setY(fight.arena().getPlayerSpawn().getY());
        return center;
    }

    void start() {
        waves.add(new Wave());
        Location center = center();
        fight.fx().burst(WadaParticle.EXPLOSION, center.clone().add(0, 1, 0), 8, START_RADIUS);
        fight.fx().sound(center, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.5f);
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        fight.zones().wave(center, START_RADIUS, settings.getShockwaveSpeed(), settings.getShockwave().getSize());
    }

    /**
     * Every tick.
     */
    void tick() {
        if (waves.isEmpty()) {
            return;
        }
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        FrostHydraConfig.Strike strike = settings.getShockwave();
        Location center = center();
        for (Wave wave : new ArrayList<>(waves)) {
            wave.radius += settings.getShockwaveSpeed();
            if (wave.radius > fight.config().getArenaRadius()) {
                waves.remove(wave);
                continue;
            }
            for (Fighter fighter : fight.targets()) {
                Player player = fighter.player();
                Location at = player.getLocation();
                if (Math.abs(FrostHydraMap.flatDistance(center, at) - wave.radius) > strike.getSize() / 2
                        || !wave.passed.add(fighter.getId())) {
                    continue;
                }
                // The jump counts when the ring reaches the player.
                if (!((Entity) player).isOnGround() && at.getY() - fight.arena().floor(at).getY() > 0.05) {
                    continue;
                }
                if (fight.covered(center, fighter)) {
                    continue;
                }
                Vector push = at.toVector().subtract(center.toVector()).setY(0);
                if (push.lengthSquared() > 1.0E-4) {
                    player.setVelocity(push.normalize().multiply(settings.getShockwaveKnockback()).setY(HIT_LIFT));
                }
                fight.frost().add(fighter, strike.getFrost());
            }
        }
    }

    void clear() {
        waves.clear();
    }

}

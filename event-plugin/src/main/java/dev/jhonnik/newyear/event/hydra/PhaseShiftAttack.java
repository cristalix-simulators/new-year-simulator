package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The turn to the next phase, so nobody misses it: the hydra rears up and cannot be hurt, a storm gathers and pushes the
 * players away, and at its peak the weather changes and a shockwave bursts out.
 */
final class PhaseShiftAttack extends HydraAttack {

    private static final int GATHER_UNTIL = 64;
    private static final int PUSH_PERIOD = 8;
    private static final int SPIRAL_ARMS = 3;
    private static final double PUSH_RADIUS = 16;
    private static final double PUSH = 0.9;
    private static final double LIFT = 0.45;
    private static final float TURN = 5;

    PhaseShiftAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "midmeteor";
    }

    @Override
    int duration() {
        return 100;
    }

    @Override
    void start() {
        Location hydra = fight.arena().getHydra();
        fight.toast(ArenaPayload.STYLE_DANGER, fight.phase() == 2
                ? fight.config().getMessages().getSecondPhase() : fight.config().getMessages().getThirdPhase());
        fight.fx().sound(hydra, Sound.ENTITY_ENDERDRAGON_GROWL, 4f, 0.5f);
        fight.fx().burst(WadaParticle.EXPLOSION, hydra.clone().add(0, 8, 0), 12, 5);
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return middle == null ? null : new Look(middle, 0, TURN);
    }

    @Override
    void tick(int time) {
        Location center = fight.arena().getHydra();
        center.setY(fight.arena().getPlayerSpawn().getY());
        if (time < GATHER_UNTIL) {
            // Arms of snow that wind in to the hydra and rise.
            double part = (double) time / GATHER_UNTIL;
            for (int arm = 0; arm < SPIRAL_ARMS; arm++) {
                double angle = time * 0.25 + arm * 2 * Math.PI / SPIRAL_ARMS;
                double radius = 18 * (1 - part) + 3;
                fight.fx().burst(WadaParticle.FROSTBITE,
                        center.clone().add(Math.cos(angle) * radius, 1 + part * 12, Math.sin(angle) * radius), 6, 0.6);
            }
            if (time % PUSH_PERIOD == 0) {
                push(center);
            }
            return;
        }
        if (time == GATHER_UNTIL) {
            fight.fx().burst(WadaParticle.EXPLOSION, center.clone().add(0, 4, 0), 30, 10);
            fight.fx().burst(WadaParticle.SNOW, center.clone().add(0, 4, 0), 300, 20);
            fight.fx().sound(center, Sound.ENTITY_LIGHTNING_THUNDER, 4f, 0.8f);
            fight.fx().sound(center, Sound.ENTITY_WITHER_SPAWN, 2f, 0.6f);
            fight.players().forEach(player -> player.setPlayerWeather(WeatherType.DOWNFALL));
            fight.waves().start();
        }
    }

    private void push(Location center) {
        fight.fx().sound(center, Sound.ENTITY_ENDERDRAGON_FLAP, 3f, 0.6f);
        for (Fighter fighter : fight.targetsIn(center, PUSH_RADIUS)) {
            Player player = fighter.player();
            Vector away = player.getLocation().toVector().subtract(center.toVector()).setY(0);
            if (away.lengthSquared() > 1.0E-4) {
                player.setVelocity(away.normalize().multiply(PUSH).setY(LIFT));
            }
        }
    }

}

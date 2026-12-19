package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * The right head breathes in and slowly turns after a player: everybody near is pulled to it, at the mouth they get
 * frostbite. A burning lantern holds a player against the pull.
 */
final class FrostBreathAttack extends HydraAttack {

    private static final int FROM_TICK = 30;
    private static final int TO_TICK = 84;
    private static final int FROST_PERIOD = 10;
    private static final int EFFECT_PERIOD = 3;
    private static final int STREAMS = 4;
    private static final double TICKS_PER_SECOND = 20;
    private static final double MIN_PULL_DISTANCE = 0.5;
    private static final float AIM_TURN = 6;
    private static final float SWEEP_TURN = 1.2f;

    FrostBreathAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "rightvacuum";
    }

    @Override
    int duration() {
        return 100;
    }

    @Override
    void start() {
        hunt(fight.aggro().victim());
        fight.toast(ArenaPayload.STYLE_DANGER, fight.config().getMessages().getFrostBreath());
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        List<Double> head = fight.config().getBoss().getRightHead();
        // A wall protects from the breath too.
        warning(fight.zones().pull(head, settings.getBreathRadius(), TO_TICK));
        warning(fight.zones().mouth(head, settings.getBreathMouthRadius(), TO_TICK));
    }

    @Override
    Look look(int time) {
        Fighter victim = victim();
        if (victim == null || time > TO_TICK) {
            return null;
        }
        return new Look(victim.player().getLocation(), fight.config().getBoss().getRightHead().get(0),
                time < FROM_TICK ? AIM_TURN : SWEEP_TURN);
    }

    @Override
    void tick(int time) {
        if (time < FROM_TICK || time > TO_TICK) {
            return;
        }
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        Location mouth = fight.head(HydraHead.RIGHT);
        if (time % EFFECT_PERIOD == 0) {
            // Streams of air that run into the mouth from all over the front of the hydra.
            for (int i = 0; i < STREAMS; i++) {
                Location far = fight.arena().randomPoint(settings.getBreathRadius(), settings.getBreathRadius() + 8,
                        fight.yaw(), 50).add(0, 1, 0);
                fight.fx().line(WadaParticle.GUST, far, mouth, 8);
            }
        }
        if (time == FROM_TICK) {
            fight.fx().sound(mouth, Sound.ENTITY_ENDERDRAGON_GROWL, 2f, 1.4f);
        }
        for (Fighter fighter : fight.targets()) {
            Player player = fighter.player();
            Location at = player.getLocation();
            double distance = FrostHydraMap.flatDistance(mouth, at);
            if (fight.covered(mouth, fighter)) {
                continue;
            }
            if (distance <= settings.getBreathRadius() && distance > MIN_PULL_DISTANCE
                    && !fight.lanterns().warms(at)) {
                Vector pull = mouth.toVector().subtract(at.toVector()).setY(0).normalize()
                        .multiply(settings.getBreathPull());
                player.setVelocity(pull.setY(player.getVelocity().getY()));
            }
            if (distance <= settings.getBreathMouthRadius() && (time - FROM_TICK) % FROST_PERIOD == 0) {
                fight.frost().add(fighter, settings.getBreathFrostPerSecond() * FROST_PERIOD / TICKS_PER_SECOND);
            }
        }
    }

}

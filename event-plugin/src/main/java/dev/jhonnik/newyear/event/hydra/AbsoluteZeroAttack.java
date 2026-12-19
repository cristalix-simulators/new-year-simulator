package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;

/**
 * Everybody who is not at a burning lantern freezes at once, unless the hydra is hit enough while it gathers the cold.
 */
final class AbsoluteZeroAttack extends HydraAttack {

    private static final int WARNING_TICK = 30;
    private static final int STRIKE_TICK = 100;
    private static final int EFFECT_PERIOD = 5;
    private static final float TURN = 3;

    AbsoluteZeroAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "midsingularity";
    }

    @Override
    int duration() {
        return 135;
    }

    @Override
    Interrupt interrupt() {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        return new Interrupt(WARNING_TICK, STRIKE_TICK - 2, settings.getAbsoluteZeroInterruptHits(),
                settings.getAbsoluteZeroStun(), settings.getAbsoluteZeroGifts());
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return time < STRIKE_TICK && middle != null ? new Look(middle, 0, TURN) : null;
    }

    @Override
    void tick(int time) {
        Location mouth = fight.head(HydraHead.MID);
        if (time == WARNING_TICK) {
            fight.toast(ArenaPayload.STYLE_DANGER, fight.config().getMessages().getAbsoluteZero());
            fight.fx().sound(mouth, Sound.ENTITY_WITHER_SPAWN, 1.5f, 1.2f);
            // Where it is safe: the light of the burning lanterns.
            double safe = fight.config().getFrost().getLanternRadius();
            for (Location lantern : fight.lanterns().litPlaces()) {
                warning(fight.zones().safe(fight.arena().floor(lantern), safe, STRIKE_TICK - WARNING_TICK));
            }
        }
        if (time >= WARNING_TICK && time < STRIKE_TICK && time % EFFECT_PERIOD == 0) {
            fight.fx().burst(WadaParticle.FROST, mouth, 15, 2);
        }
        if (time != STRIKE_TICK) {
            return;
        }
        double radius = fight.config().getArenaRadius();
        Location center = fight.arena().floor(fight.arena().getHydra()).add(0, 1, 0);
        fight.fx().burst(WadaParticle.FROSTBITE, center, 200, radius);
        fight.fx().sound(center, Sound.BLOCK_GLASS_BREAK, 3f, 0.5f);
        for (Fighter fighter : fight.targets()) {
            if (!fight.lanterns().warms(fighter.player().getLocation())) {
                fight.frost().freezeAtOnce(fighter);
            }
        }
    }

}

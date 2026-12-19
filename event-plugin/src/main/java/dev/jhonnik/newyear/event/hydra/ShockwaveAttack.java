package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import org.bukkit.Location;
import org.bukkit.Sound;

/**
 * The hydra slams a head into the floor and a shockwave runs over the arena: jump over it. Later phases send more waves
 * one after another.
 */
final class ShockwaveAttack extends HydraAttack {

    private static final int[] WAVES = {30, 46, 60};
    private static final int WARNING_PERIOD = 5;
    private static final float TURN = 8;

    ShockwaveAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "rightsummon";
    }

    @Override
    int duration() {
        return 70;
    }

    @Override
    void start() {
        fight.toast(ArenaPayload.STYLE_DANGER, fight.config().getMessages().getShockwave());
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return time < WAVES[0] && middle != null ? new Look(middle, 0, TURN) : null;
    }

    @Override
    void tick(int time) {
        if (time < WAVES[0] && time % WARNING_PERIOD == 0) {
            Location center = fight.arena().getHydra();
            center.setY(fight.arena().getPlayerSpawn().getY());
            fight.fx().sound(center, Sound.BLOCK_NOTE_BASEDRUM, 3f, 0.5f + time / 40f);
        }
        for (int i = 0; i < Math.min(fight.phase(), WAVES.length); i++) {
            if (time == WAVES[i]) {
                fight.waves().start();
            }
        }
    }

}

package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import org.bukkit.Location;

/**
 * The right head calls ice elves in front of the hydra. While any of them lives, the hydra is shielded.
 */
final class IceElvesAttack extends HydraAttack {

    private static final int SUMMON_TICK = 32;
    private static final double SPREAD = 75;
    private static final float TURN = 4;

    IceElvesAttack(FrostHydraFight fight) {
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
    Look look(int time) {
        Location middle = fight.middle();
        return time < SUMMON_TICK && middle != null ? new Look(middle, 0, TURN) : null;
    }

    @Override
    void tick(int time) {
        if (time != SUMMON_TICK) {
            return;
        }
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        FrostHydraConfig.Minion elf = settings.getElfMinion();
        int count = Math.min(settings.getElfLimit(),
                settings.getElfBase() + fight.startPlayers() / settings.getElfPlayersPer());
        for (int i = 0; i < count; i++) {
            fight.minions().spawn(true, fight.arena().randomPoint(elf.getMinSpawnDistance(), elf.getMaxSpawnDistance(),
                    fight.yaw(), SPREAD));
        }
        fight.toast(ArenaPayload.STYLE_DANGER, fight.config().getMessages().getElves());
    }

}

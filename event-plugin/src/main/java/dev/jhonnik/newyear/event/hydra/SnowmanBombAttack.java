package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;

/**
 * The hydra turns to a player and spits out a snowman, which rolls to the nearest one and explodes.
 */
final class SnowmanBombAttack extends HydraAttack {

    private static final int SPIT_TICK = 25;
    private static final int FLIGHT_TICKS = 16;
    private static final double ARC = 6;
    private static final double SPREAD = 45;
    private static final float TURN = 6;

    SnowmanBombAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "leftmissile";
    }

    @Override
    int duration() {
        return 60;
    }

    @Override
    void start() {
        hunt(fight.aggro().victim());
    }

    @Override
    Look look(int time) {
        Fighter victim = victim();
        return time < SPIT_TICK && victim != null ? new Look(victim.player().getLocation(), 0, TURN) : null;
    }

    @Override
    void tick(int time) {
        if (time != SPIT_TICK) {
            return;
        }
        FrostHydraConfig.Minion settings = fight.config().getAttacks().getSnowmanMinion();
        Location at = fight.arena().randomPoint(settings.getMinSpawnDistance(), settings.getMaxSpawnDistance(),
                fight.yaw(), SPREAD);
        fight.fx().sound(fight.head(HydraHead.LEFT), Sound.ENTITY_SNOWMAN_SHOOT, 3f, 0.7f);
        fight.projectiles().fly(Material.SNOW_BLOCK, fight.head(HydraHead.LEFT), at, FLIGHT_TICKS, ARC,
                () -> fight.minions().spawn(false, at));
    }

}

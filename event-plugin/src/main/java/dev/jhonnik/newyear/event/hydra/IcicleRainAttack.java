package dev.jhonnik.newyear.event.hydra;

/**
 * The left head calls a heavy rain: with every flash icicles fall where players are heading.
 */
final class IcicleRainAttack extends HydraAttack {

    private static final int FIRST_TICK = 20;
    private static final int LAST_TICK = 84;
    private static final int PERIOD = 6;
    private static final int FALL_TICKS = 30;
    private static final float TURN = 3;

    IcicleRainAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "leftshout";
    }

    @Override
    int duration() {
        return 124;
    }

    @Override
    void start() {
        hunt(fight.aggro().victim());
    }

    @Override
    Look look(int time) {
        Fighter victim = victim();
        return victim == null ? null : new Look(victim.player().getLocation(), 0, TURN);
    }

    @Override
    void tick(int time) {
        if (time < FIRST_TICK || time > LAST_TICK || (time - FIRST_TICK) % PERIOD != 0) {
            return;
        }
        for (Fighter fighter : fight.storm().randomTargets(fight.storm().volley())) {
            aimAt(fighter);
            warning(fight.storm().drop(fighter, FALL_TICKS));
        }
    }

}

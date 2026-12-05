package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One attack of the hydra. It goes along its animation: times are ticks from the start of the animation.
 */
abstract class HydraAttack {

    /**
     * An attack that can be broken off by hitting the hydra enough while the head gathers it.
     */
    record Interrupt(int fromTick, int toTick, double hitsPerPlayer, Duration stun, int gifts) {
    }

    /**
     * What the hydra turns to.
     *
     * @param side  how far to the left of the middle the mouth that aims is
     * @param speed degrees a tick at most
     */
    record Look(Location point, double side, float speed) {
    }

    protected final FrostHydraFight fight;
    private final List<Integer> warnings = new ArrayList<>();
    private UUID victim;

    protected HydraAttack(FrostHydraFight fight) {
        this.fight = fight;
    }

    /**
     * The name of the animation of the model.
     */
    abstract String animation();

    abstract int duration();

    /**
     * Picks the targets and shows the first warnings.
     */
    void start() {
    }

    /**
     * Every tick while the animation goes, from 0.
     */
    abstract void tick(int time);

    /**
     * What the hydra turns to at this time, {@code null} to keep still.
     */
    Look look(int time) {
        return null;
    }

    Interrupt interrupt() {
        return null;
    }

    /**
     * Turns the attack to this player, the hydra goes after them from now on.
     */
    protected void hunt(Fighter fighter) {
        fight.aggro().mark(fighter);
        aimAt(fighter);
    }

    protected void aimAt(Fighter fighter) {
        victim = fighter == null ? null : fighter.getId();
    }

    protected Fighter anyTarget() {
        List<Fighter> targets = fight.targets();
        return targets.isEmpty() ? null : targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
    }

    /**
     * The player the attack goes for. When they left or froze the hydra picks another one, {@code null} when nobody is
     * left.
     */
    protected Fighter victim() {
        for (Fighter fighter : fight.targets()) {
            if (fighter.getId().equals(victim)) {
                return fighter;
            }
        }
        Fighter other = fight.aggro().victim();
        aimAt(other);
        return other;
    }

    /**
     * A warning that has to vanish when the attack is broken off.
     */
    protected void warning(int zone) {
        warnings.add(zone);
    }

    void abort() {
        warnings.forEach(fight.zones()::remove);
        warnings.clear();
    }

}

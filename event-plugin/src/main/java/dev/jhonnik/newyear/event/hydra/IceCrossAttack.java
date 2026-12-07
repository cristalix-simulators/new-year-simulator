package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.util.Vector;

/**
 * The hydra turns to the players, then two diagonals through it are struck one after the other, and slippery ice stays
 * on them.
 */
final class IceCrossAttack extends HydraAttack {

    private static final int LOCK_TICK = 8;
    private static final int LEFT_TICK = 30;
    private static final int RIGHT_TICK = 45;
    private static final float TURN = 14;

    private Location[] left;
    private Location[] right;

    IceCrossAttack(FrostHydraFight fight) {
        super(fight);
    }

    /**
     * The poses of both side heads and their balls in one animation.
     */
    @Override
    String animation() {
        return "atomiccross";
    }

    @Override
    int duration() {
        return 60;
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return time < LOCK_TICK && middle != null ? new Look(middle, 0, TURN) : null;
    }

    private Location[] diagonal(int side) {
        Vector way = fight.forward().add(fight.left().multiply(side)).normalize();
        Location center = fight.arena().floor(fight.arena().getHydra());
        double radius = fight.config().getArenaRadius();
        return new Location[]{
                fight.arena().edge(center, way.clone().multiply(-1), radius),
                fight.arena().edge(center, way, radius)
        };
    }

    @Override
    void tick(int time) {
        if (time == LOCK_TICK) {
            left = diagonal(1);
            right = diagonal(-1);
            double width = fight.config().getAttacks().getCross().getSize();
            Location source = fight.arena().getHydra();
            warning(fight.zones().strikeLine(left[0], left[1], width, LEFT_TICK - LOCK_TICK, source));
            warning(fight.zones().strikeLine(right[0], right[1], width, RIGHT_TICK - LOCK_TICK, source));
        } else if (time == LEFT_TICK) {
            strike(HydraHead.LEFT, left);
        } else if (time == RIGHT_TICK) {
            strike(HydraHead.RIGHT, right);
        }
    }

    private void strike(HydraHead head, Location[] line) {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        double width = settings.getCross().getSize();
        Location from = fight.arena().floor(line[0]).add(0, 0.5, 0);
        Location to = fight.arena().floor(line[1]).add(0, 0.5, 0);
        fight.fx().line(WadaParticle.FROSTBITE, fight.head(head), to, 60);
        fight.fx().line(WadaParticle.SHATTER, from, to, 90);
        fight.fx().sound(fight.head(head), Sound.BLOCK_GLASS_BREAK, 2f, 0.7f);
        fight.strikeLine(line[0], line[1], width, settings.getCross().getFrost(), fight.arena().getHydra());
        // The zone lies on the floor, the particles fly half a block above it.
        fight.hazards().iceLine(fight.arena().floor(line[0]), fight.arena().floor(line[1]), width, FrostHydraFight.ticks(settings.getIceLineDuration()));
    }

}

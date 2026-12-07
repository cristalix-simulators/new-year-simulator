package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;

/**
 * The left head takes aim at a player, the line follows them, then it stops and an icicle goes along it.
 */
final class IcicleShotAttack extends HydraAttack {

    private static final int LOCK_TICK = 10;
    private static final int SHOT_TICK = 36;
    private static final int FLIGHT_TICKS = 5;
    private static final double SHOT_HEIGHT = 1;
    private static final float TURN = 14;

    private Location aim;
    private Location from;
    private Location to;

    IcicleShotAttack(FrostHydraFight fight) {
        super(fight);
    }

    @Override
    String animation() {
        return "leftrailgun";
    }

    @Override
    int duration() {
        return 40;
    }

    @Override
    void start() {
        hunt(fight.aggro().victim());
        aim = victim().player().getLocation();
        warning(fight.zones().aimLine(fight.config().getBoss().getLeftHead(),
                fight.config().getAttacks().getIcicle().getSize(), LOCK_TICK));
    }

    private double side() {
        return fight.config().getBoss().getLeftHead().get(0);
    }

    @Override
    Look look(int time) {
        return time < LOCK_TICK ? new Look(aim, side(), TURN) : null;
    }

    private void lay() {
        from = fight.arena().floor(fight.head(HydraHead.LEFT));
        to = fight.arena().edge(from, fight.forward(), fight.config().getArenaRadius());
    }

    @Override
    void tick(int time) {
        FrostHydraConfig.Strike settings = fight.config().getAttacks().getIcicle();
        Fighter victim = victim();
        if (time < LOCK_TICK) {
            if (victim != null) {
                aim = victim.player().getLocation();
            }
        } else if (time == LOCK_TICK) {
            if (victim != null) {
                aim = fight.lead(victim, SHOT_TICK - LOCK_TICK);
            }
            fight.snapTo(aim, side());
            lay();
            warning(fight.zones().strikeLine(from, to, settings.getSize(), SHOT_TICK - LOCK_TICK, from));
            fight.fx().sound(from, Sound.BLOCK_NOTE_PLING, 1.5f, 0.8f);
        } else if (time == SHOT_TICK) {
            Location end = to.clone().add(0, SHOT_HEIGHT, 0);
            fight.fx().line(WadaParticle.FROSTBITE, fight.head(HydraHead.LEFT), end, 80);
            fight.fx().sound(from, Sound.BLOCK_GLASS_BREAK, 2f, 0.5f);
            fight.projectiles().fly(Material.PACKED_ICE, fight.head(HydraHead.LEFT), end, FLIGHT_TICKS, 0, () -> {
            });
            fight.strikeLine(from, to, settings.getSize(), settings.getFrost(), from);
        }
    }

}

package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Meteors of ice: the first three fly into the burning lanterns, the others into players. A lantern that is hit goes
 * out.
 */
final class IceMeteorAttack extends HydraAttack {

    private static final int[] FLASHES = {65, 70, 75, 80};
    private static final int LANTERN_METEORS = 3;
    private static final int FALL_TICKS = 22;
    private static final double SKY = 22;
    private static final float TURN = 3;

    private final Deque<Location> lanterns = new ArrayDeque<>();

    IceMeteorAttack(FrostHydraFight fight) {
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
        List<Location> lit = new ArrayList<>(fight.lanterns().litPlaces());
        Collections.shuffle(lit);
        lit.stream().limit(LANTERN_METEORS).forEach(lanterns::add);
    }

    @Override
    Look look(int time) {
        Location middle = fight.middle();
        return middle == null ? null : new Look(middle, 0, TURN);
    }

    @Override
    void tick(int time) {
        for (int flash : FLASHES) {
            if (time == flash) {
                for (int i = 0; i < fight.storm().volley(); i++) {
                    launch();
                }
            }
        }
    }

    private void launch() {
        Location lantern = lanterns.poll();
        Fighter fighter = lantern == null ? anyTarget() : null;
        if (lantern == null && fighter == null) {
            return;
        }
        Location at = lantern != null ? fight.arena().floor(lantern) : fight.lead(fighter, FALL_TICKS / 2);
        FrostHydraConfig.Strike settings = fight.config().getAttacks().getMeteor();
        warning(fight.zones().strikeCircle(at, settings.getSize(), FALL_TICKS));
        Location sky = at.clone().add(fight.forward().multiply(-8)).add(0, SKY, 0);
        fight.projectiles().fly(Material.PACKED_ICE, sky, at, FALL_TICKS, 0, () -> {
            fight.fx().burst(WadaParticle.EXPLOSION, at.clone().add(0, 0.5, 0), 6, 2);
            fight.fx().burst(WadaParticle.FROST, at.clone().add(0, 0.5, 0), 50, settings.getSize());
            fight.fx().sound(at, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.7f);
            fight.strikeCircle(at, settings.getSize(), settings.getFrost());
            fight.lanterns().hit(at, settings.getSize());
        });
    }

}

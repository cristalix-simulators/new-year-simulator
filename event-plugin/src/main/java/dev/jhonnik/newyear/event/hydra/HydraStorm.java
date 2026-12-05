package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Icicles from the sky that fall on the players all the time, whatever the hydra does. The later the phase, the more
 * often.
 */
final class HydraStorm {

    private static final int FALL_TICKS = 22;
    private static final double SKY = 16;
    private static final int PLAYERS_PER_ICICLE = 4;

    private final FrostHydraFight fight;
    private long next;

    HydraStorm(FrostHydraFight fight) {
        this.fight = fight;
    }

    private int interval() {
        FrostHydraConfig.Attacks settings = fight.config().getAttacks();
        Duration interval = switch (fight.phase()) {
            case 1 -> settings.getFirstPhaseStorm();
            case 2 -> settings.getSecondPhaseStorm();
            default -> settings.getThirdPhaseStorm();
        };
        return Math.max(1, FrostHydraFight.ticks(interval));
    }

    void delay() {
        next = fight.now() + interval();
    }

    /**
     * How many players are gone for at once.
     */
    int volley() {
        return 1 + Math.max(0, fight.targets().size() - 1) / PLAYERS_PER_ICICLE;
    }

    List<Fighter> randomTargets(int count) {
        List<Fighter> targets = new ArrayList<>(fight.targets());
        Collections.shuffle(targets);
        return targets.subList(0, Math.min(count, targets.size()));
    }

    /**
     * An icicle on the place where the player is heading, with a zone that warns of it.
     *
     * @return the zone
     */
    int drop(Fighter fighter, int fallTicks) {
        FrostHydraConfig.Strike settings = fight.config().getAttacks().getIcicleRain();
        Location at = fight.lead(fighter, fallTicks);
        int warning = fight.zones().strikeCircle(at, settings.getSize(), fallTicks);
        fight.projectiles().fly(Material.PACKED_ICE, at.clone().add(0, SKY, 0), at, fallTicks, 0, () -> {
            fight.fx().burst(WadaParticle.SHATTER, at.clone().add(0, 0.5, 0), 16, settings.getSize());
            fight.fx().sound(at, Sound.BLOCK_GLASS_BREAK, 1f, 1.2f);
            fight.strikeCircle(at, settings.getSize(), settings.getFrost());
        });
        return warning;
    }

    /**
     * Every tick of the fight while the hydra is up.
     */
    void tick() {
        if (fight.now() < next) {
            return;
        }
        delay();
        // In the last phase one more.
        randomTargets(volley() + (fight.phase() >= 3 ? 1 : 0)).forEach(fighter -> drop(fighter, FALL_TICKS));
    }

}

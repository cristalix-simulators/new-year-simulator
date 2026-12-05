package dev.jhonnik.newyear.event.hydra;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import org.bukkit.Location;
import org.bukkit.Sound;

import java.util.ArrayList;
import java.util.List;

/**
 * The warm lanterns of the arena. A lit one warms the players around it, a meteor puts it out for a while.
 */
final class HydraLanterns {

    private static final int SECOND = 20;
    private static final double LABEL_HEIGHT = 2.8;

    private static final class Lantern {

        private final Location at;
        private long outUntil;
        private WorldText label;

        private Lantern(Location at) {
            this.at = at;
        }
    }

    private final FrostHydraFight fight;
    private final List<Lantern> lanterns = new ArrayList<>();

    HydraLanterns(FrostHydraFight fight) {
        this.fight = fight;
        for (Location at : fight.arena().getLanterns()) {
            lanterns.add(new Lantern(at));
        }
    }

    private boolean isLit(Lantern lantern) {
        return lantern.outUntil <= fight.now();
    }

    /**
     * Whether the place is in the light of a burning lantern.
     */
    boolean warms(Location location) {
        double radius = fight.config().getFrost().getLanternRadius();
        for (Lantern lantern : lanterns) {
            if (isLit(lantern) && FrostHydraMap.flatDistance(lantern.at, location) <= radius) {
                return true;
            }
        }
        return false;
    }

    List<FrostHydraPayload.Mark> marks() {
        return lanterns.stream()
                .map(lantern -> HydraMarks.of(isLit(lantern) ? FrostHydraPayload.MARK_LANTERN
                        : FrostHydraPayload.MARK_LANTERN_OUT, lantern.at))
                .toList();
    }

    List<Location> litPlaces() {
        return lanterns.stream().filter(this::isLit).map(lantern -> lantern.at.clone()).toList();
    }

    /**
     * Puts out the lanterns that are inside the area.
     */
    void hit(Location center, double radius) {
        for (Lantern lantern : lanterns) {
            if (isLit(lantern) && FrostHydraMap.flatDistance(lantern.at, center) <= radius) {
                lantern.outUntil = fight.now()
                        + FrostHydraFight.ticks(fight.config().getFrost().getLanternOutDuration());
                fight.fx().sound(lantern.at, Sound.BLOCK_FIRE_EXTINGUISH, 2f, 0.8f);
                fight.toast(fight.config().getMessages().getLanternOut());
                show(lantern);
            }
        }
    }

    private void show(Lantern lantern) {
        String text = isLit(lantern)
                ? NewYearI18n.FROST_HYDRA_LANTERN
                : SimulatorI18n.of(NewYearI18n.FROST_HYDRA_LANTERN_OUT,
                (lantern.outUntil - fight.now() + SECOND - 1) / SECOND);
        if (lantern.label == null) {
            lantern.label = fight.fx().text(text, lantern.at.clone().add(0, LABEL_HEIGHT, 0), 1);
        } else {
            fight.fx().setText(lantern.label, text);
        }
    }

    /**
     * Every tick.
     */
    void tick() {
        if (fight.now() % SECOND != 0) {
            return;
        }
        double radius = fight.config().getFrost().getLanternRadius();
        for (Lantern lantern : lanterns) {
            show(lantern);
            if (isLit(lantern)) {
                fight.fx().repeat(WadaParticle.FLAME, lantern.at.clone().add(0, 0.2, 0), SpawnZone.circle(radius),
                        SECOND / 2, SECOND);
            } else {
                fight.fx().burst(WadaParticle.SMOKE, lantern.at.clone().add(0, 1.5, 0), 6, 0.4);
            }
        }
    }

}

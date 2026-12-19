package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import org.bukkit.Location;
import org.bukkit.Sound;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The warm lanterns of the arena. A lit one warms the players around it, a meteor puts it out for a while.
 */
final class HydraLanterns {

    private static final int SECOND = 20;
    private static final double LABEL_HEIGHT = 2.8;
    private static final String IDLE = "idle";
    private static final String OUT = "out";

    private static final class Lantern {

        private final Location at;
        private final FrostHydraEntity model;
        private long outUntil;
        private WorldText label;
        /**
         * The zone of its light on the floor, 0 while it is out.
         */
        private int zone;

        private Lantern(Location at, FrostHydraEntity model) {
            this.at = at;
            this.model = model;
        }
    }

    private final FrostHydraFight fight;
    private final List<Lantern> lanterns = new ArrayList<>();
    /**
     * The lanterns that burn: one that was out and burns again gets its flame back.
     */
    private final Set<Lantern> lit = new HashSet<>();

    HydraLanterns(FrostHydraFight fight) {
        this.fight = fight;
        for (Location at : fight.arena().getLanterns()) {
            EntityModelDisplay model = fight.config().getLanternModel();
            Lantern lantern = new Lantern(at, new FrostHydraEntity(model, at, IDLE, fight::isViewer));
            lanterns.add(lantern);
            lit.add(lantern);
            light(lantern);
        }
    }

    /**
     * Shows on the floor how far the lantern warms.
     */
    private void light(Lantern lantern) {
        lantern.zone = fight.zones().warm(lantern.at, fight.config().getFrost().getLanternRadius());
    }

    private void putOut(Lantern lantern) {
        fight.zones().remove(lantern.zone);
        lantern.zone = 0;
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
                lantern.model.setAnimation(OUT);
                putOut(lantern);
                fight.fx().burst(WadaParticle.SMOKE, lantern.at.clone().add(0, 1, 0), 24, 0.6);
                fight.fx().sound(lantern.at, Sound.BLOCK_FIRE_EXTINGUISH, 2f, 0.8f);
                fight.toast(ArenaPayload.STYLE_INFO, fight.config().getMessages().getLanternOut());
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
     * Takes the models of the lanterns away.
     */
    void clear() {
        lanterns.forEach(lantern -> lantern.model.remove());
        lanterns.clear();
        lit.clear();
    }

    /**
     * Every tick.
     */
    void tick() {
        if (fight.now() % SECOND != 0) {
            return;
        }
        for (Lantern lantern : lanterns) {
            show(lantern);
            if (isLit(lantern)) {
                if (lit.add(lantern)) {
                    lantern.model.setAnimation(IDLE);
                    light(lantern);
                    fight.fx().burst(WadaParticle.FLAME, lantern.at.clone().add(0, 1, 0), 24, 0.6);
                }
                fight.fx().burst(WadaParticle.FLAME, lantern.at.clone().add(0, 1.4, 0), 3, 0.25);
            } else {
                lit.remove(lantern);
                fight.fx().burst(WadaParticle.SMOKE, lantern.at.clone().add(0, 1.5, 0), 6, 0.4);
            }
        }
    }

}

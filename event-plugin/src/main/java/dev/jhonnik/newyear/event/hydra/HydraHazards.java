package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/**
 * What the attacks leave on the floor and slows whoever walks in it: snow drifts and lines of ice.
 */
final class HydraHazards {

    private static final int PERIOD = 5;
    private static final int SLOW_TICKS = 12;

    /**
     * A circle ({@code to} is {@code null}) or a line.
     */
    private record Hazard(Location from, Location to, double size, int amplifier, long until) {

        private boolean covers(Location location) {
            return to == null
                    ? FrostHydraMap.flatDistance(from, location) <= size
                    : FrostHydraMap.lineDistance(location, from, to) <= size / 2;
        }
    }

    private final FrostHydraFight fight;
    private final List<Hazard> hazards = new ArrayList<>();

    HydraHazards(FrostHydraFight fight) {
        this.fight = fight;
    }

    void drift(Location center, double radius, int durationTicks) {
        hazards.add(new Hazard(center, null, radius, 1, fight.now() + durationTicks));
        fight.zones().slowCircle(center, radius, durationTicks);
    }

    void iceLine(Location from, Location to, double width, int durationTicks) {
        hazards.add(new Hazard(from, to, width, 0, fight.now() + durationTicks));
        fight.zones().slowLine(from, to, width, durationTicks);
    }

    /**
     * Every tick.
     */
    void tick() {
        if (fight.now() % PERIOD != 0) {
            return;
        }
        hazards.removeIf(hazard -> hazard.until() <= fight.now());
        for (Fighter fighter : fight.targets()) {
            Player player = fighter.player();
            int amplifier = -1;
            for (Hazard hazard : hazards) {
                if (hazard.covers(player.getLocation())) {
                    amplifier = Math.max(amplifier, hazard.amplifier());
                }
            }
            if (amplifier >= 0) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, SLOW_TICKS, amplifier), true);
            }
        }
    }

    void clear() {
        hazards.clear();
    }

}

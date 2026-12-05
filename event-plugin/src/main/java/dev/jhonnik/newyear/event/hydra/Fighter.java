package dev.jhonnik.newyear.event.hydra;

import gg.cristalix.wada.component.reactiveprogress.data.type.WorldReactiveProgress;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * A player of the fight: the frostbite, the buffs and the points. Times are ticks of the fight.
 */
@Getter
@Setter
class Fighter {

    private final UUID id;
    private double frost;
    private long frozenUntil;
    /**
     * How far team mates got with setting the player free, in ticks of one helper.
     */
    private double revive;
    /**
     * The words over a frozen player.
     */
    private WorldText iceText;
    /**
     * How far the team mates are with setting the player free, {@code null} while nobody does.
     */
    private WorldReactiveProgress iceBar;
    private long immuneUntil;
    /**
     * The block of ice over a frozen player.
     */
    private ArmorStand ice;
    /**
     * Where the player was a tick ago and how fast they go along the ground, smoothed: the attacks aim ahead.
     */
    private Location last;
    private Vector motion = new Vector();
    private final Map<HydraBuff, Long> buffs = new EnumMap<>(HydraBuff.class);
    private int score;
    /**
     * When the current score was reached: of two equal ones the earlier is higher.
     */
    private long scoredAt;

    Fighter(UUID id) {
        this.id = id;
    }

    Player player() {
        return Bukkit.getPlayer(id);
    }

    void follow() {
        Player player = player();
        if (player == null) {
            return;
        }
        Location now = player.getLocation();
        if (last != null && last.getWorld() == now.getWorld()) {
            Vector step = now.toVector().subtract(last.toVector()).setY(0);
            motion.multiply(0.8).add(step.multiply(0.2));
        }
        last = now;
    }

    boolean isFrozen() {
        return frozenUntil > 0;
    }

    boolean has(HydraBuff buff, long tick) {
        Long end = buffs.get(buff);
        return end != null && end > tick;
    }

    void addScore(int points, long tick) {
        score += points;
        scoredAt = tick;
    }

}

package dev.jhonnik.newyear.event.arena;

import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * Messages of an arena event.
 *
 * <p>Messages go out as notifications: the client translates them, a plain chat message would show the key.
 */
public class ArenaMessenger {

    public void send(Player player, String messageKey, Object... arguments) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (messageKey != null && !messageKey.isEmpty() && simulatorPlayer != null) {
            NotificationService.send(simulatorPlayer, messageKey, arguments);
        }
    }

    public void send(Iterable<Player> players, String messageKey, Object... arguments) {
        for (Player player : players) {
            send(player, messageKey, arguments);
        }
    }

    /**
     * A notification that stays on the screen for the given time, for results that need reading.
     */
    public void sendLong(Player player, Duration duration, String messageKey, Object... arguments) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (messageKey == null || messageKey.isEmpty() || simulatorPlayer == null) {
            return;
        }

        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage(NotificationService.format(messageKey, arguments))
                .setDuration(duration.toMillis() / 1000.0));
    }
}

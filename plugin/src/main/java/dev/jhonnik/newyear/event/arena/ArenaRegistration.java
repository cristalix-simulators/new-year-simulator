package dev.jhonnik.newyear.event.arena;

import dev.jhonnik.newyear.sound.NewYearSounds;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.abuse.AbuseClientService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The list of players registered for an arena event. Every arena event (snow sumo, sleigh race) registers and
 * unregisters players the same way, so this is the one place for it: the list, the limit, the refusals and what the
 * popup of the players shows (whether they are on the list and how many are).
 */
public final class ArenaRegistration {

    /**
     * What decides whether a request is accepted. It comes from the config of the event and is read for every
     * request, so a config reload takes effect at once.
     *
     * @param available          whether the arena works on this server
     * @param limit              how many players fit, {@link Integer#MAX_VALUE} for no limit
     * @param unavailableMessage sent when the arena does not work
     * @param closedMessage      sent when the registration is not open
     * @param fullMessage        sent when the list is full
     */
    public record Rules(boolean available, int limit, String unavailableMessage, String closedMessage,
                        String fullMessage) {
    }

    private final AbuseClientService abuseService;
    private final ArenaMessenger messenger;
    private final Set<UUID> registered = new LinkedHashSet<>();
    private boolean open;

    public ArenaRegistration(AbuseClientService abuseService, ArenaMessenger messenger) {
        this.abuseService = abuseService;
        this.messenger = messenger;
    }

    /**
     * Opens a new, empty list and tells everybody that nobody is on it.
     */
    public void open() {
        registered.clear();
        open = true;
        abuseService.updateInviteCounts(0);
    }

    public boolean isOpen() {
        return open;
    }

    /**
     * Puts the player on the list or takes them off it, and tells their popup what the server now knows. Joining and
     * leaving are shown by the popup only, only refusals go to the player.
     */
    public void register(Player player, boolean join, Rules rules) {
        if (!rules.available()) {
            messenger.send(player, rules.unavailableMessage());
            return;
        }
        if (!open) {
            messenger.send(player, rules.closedMessage());
            return;
        }

        UUID id = player.getUniqueId();
        if (join) {
            if (!registered.contains(id) && registered.size() >= rules.limit()) {
                messenger.send(player, rules.fullMessage());
                return;
            }
            if (registered.add(id)) {
                NewYearSounds.play(player, NewYearSound.EVENT_JOIN);
            }
        } else if (registered.remove(id)) {
            NewYearSounds.play(player, NewYearSound.EVENT_LEAVE);
        }
        abuseService.setInviteRegistered(player, registered.contains(id));
        abuseService.updateInviteCounts(registered.size());
    }

    /**
     * A player who left the server is off the list.
     */
    public void leave(Player player) {
        if (registered.remove(player.getUniqueId()) && open) {
            abuseService.updateInviteCounts(registered.size());
        }
    }

    /**
     * Closes the registration and gives the players who are still online.
     */
    public List<Player> close() {
        List<Player> players = new ArrayList<>();
        for (UUID id : registered) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                players.add(player);
            }
        }
        clear();
        return players;
    }

    /**
     * Drops the list and closes the registration.
     */
    public void clear() {
        registered.clear();
        open = false;
    }

}

package dev.jhonnik.newyear.event.arena;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.tab.ITabService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Messages of an arena event and the full nicknames used in them.
 *
 * <p>Messages go to the feed of the arena HUD: the client translates them, a plain chat message would show the key.
 */
@Slf4j
@RequiredArgsConstructor
public class ArenaMessenger {

    private static final String RESET = "§r";

    private final MessageService messageService;
    private final Map<UUID, String> names = new HashMap<>();

    public void send(Player player, String messageKey, Object... arguments) {
        if (messageKey != null && !messageKey.isEmpty()) {
            messageService.send(player, ArenaPayload.FEED,
                    new ArenaPayload.Feed(SimulatorI18n.of(messageKey, arguments)));
        }
    }

    public void send(Iterable<Player> players, String messageKey, Object... arguments) {
        for (Player player : players) {
            send(player, messageKey, arguments);
        }
    }

    /**
     * Asks the tab service for the full nickname of the player, the way the tab shows it with the rank. The color
     * is reset after it, so it does not run into the rest of the message.
     */
    public void resolveName(Player player) {
        UUID id = player.getUniqueId();
        ITabService.get().getTabView(id).getFormattedComponent(id)
                .thenAccept(component -> MinecraftServer.SERVER.postToMainThread(
                        () -> names.put(id, component.toLegacyText() + RESET)))
                .exceptionally(e -> {
                    log.warn("Failed to resolve the nickname. playerId={}", id);
                    return null;
                });
    }

    /**
     * The full nickname, or the plain name when it is not resolved yet.
     */
    public String displayName(UUID id) {
        String name = names.get(id);
        if (name != null) {
            return name;
        }
        Player player = Bukkit.getPlayer(id);
        return player == null ? "?" : player.getName();
    }

    public void clearNames() {
        names.clear();
    }

}

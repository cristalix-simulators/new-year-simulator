package dev.jhonnik.newyear.abuse.event;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseSnapshot;
import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.abuse.arena.ArenaPlayersPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaResultPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRewardsPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaWinnersPayload;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.jhonnik.newyear.abuse.event.config.ArenaEventConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The game server side of the events that run on the arena realm. An arena abuse opens a registration, when it closes
 * the registered players of this server go to the abuse service, which creates the arena and moves them there. The
 * winners are announced here, and the rewards are given when a player is back.
 *
 * <p>All of it runs on the main thread.
 */
@Slf4j
public class ArenaEventService {

    private static final class Arena {

        private final ConfigSupplier<ArenaEventConfig> config;
        private final ArenaRegistration registration;
        private long registrationEnd;

        private Arena(ConfigSupplier<ArenaEventConfig> config, ArenaRegistration registration) {
            this.config = config;
            this.registration = registration;
        }
    }

    private final RewardService rewardService;
    private final AbuseClientService abuseService;
    private final ISocketClient socketClient;
    private final ArenaMessenger messenger = new ArenaMessenger();
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final BukkitTask tickTask;

    public ArenaEventService(Plugin plugin,
                              List<ConfigSupplier<ArenaEventConfig>> configs,
                              RewardService rewardService,
                              AbuseClientService abuseService,
                              ISocketClient socketClient) {
        this.rewardService = rewardService;
        this.abuseService = abuseService;
        this.socketClient = socketClient;
        for (ConfigSupplier<ArenaEventConfig> config : configs) {
            arenas.put(config.get().getEventId(),
                    new Arena(config, new ArenaRegistration(abuseService, messenger)));
        }

        listen();
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        abuseService.addStateListener(this::onAbuseState);
    }

    private void listen() {
        socketClient.registerCapabilities(
                capability(ArenaPlayersPayload.class),
                capability(ArenaResultPayload.class),
                capability(ArenaWinnersPayload.class),
                capability(ArenaRewardsPayload.class)
        );
        socketClient.addListener(ArenaPlayersPayload.class, (_, payload) ->
                MinecraftServer.SERVER.postToMainThread(() -> onRefused(payload)));
        socketClient.addListener(ArenaWinnersPayload.class, (_, payload) ->
                MinecraftServer.SERVER.postToMainThread(() -> announce(payload)));
    }

    private static Capability capability(Class<?> payload) {
        return Capability.builder()
                .className(payload.getName())
                .namespace(SimulatorPlugin.NAMESPACE)
                .notification(true)
                .build();
    }

    // ---------------------------------------------------------------- registration

    private void onAbuseState(AbuseSnapshot snapshot) {
        if (!snapshot.active() || snapshot.getEndTime() <= System.currentTimeMillis()) {
            return;
        }

        String eventId = abuseService.getActive().map(AbuseProperties::getEventId).orElse(null);
        Arena arena = eventId == null ? null : arenas.get(eventId);
        if (arena == null || !arena.config.get().isEnabled() || arena.registration.isOpen()) {
            return;
        }

        arena.registration.open();
        arena.registrationEnd = snapshot.getEndTime();
        log.info("Arena registration opened. eventId={}", eventId);
    }

    /**
     * Registers or unregisters the player, up to the limit of the event.
     */
    public void register(Player player, String eventId, boolean register) {
        Arena arena = arenas.get(eventId);
        if (arena == null) {
            return;
        }
        ArenaEventConfig config = arena.config.get();
        arena.registration.register(player, register, new ArenaRegistration.Rules(config.isEnabled(),
                config.getMaxPlayers() > 0 ? config.getMaxPlayers() : Integer.MAX_VALUE,
                config.getUnavailableMessage(), config.getClosedMessage(), config.getFullMessage()));
    }

    private void tick() {
        long now = System.currentTimeMillis();
        arenas.forEach((eventId, arena) -> {
            if (!arena.registration.isOpen() || now < arena.registrationEnd) {
                return;
            }
            List<Player> registered = arena.registration.close();
            if (!registered.isEmpty()) {
                List<UUID> players = registered.stream().map(Player::getUniqueId).toList();
                List<UUID> hiding = registered.stream().filter(ArenaEventService::hidesPlayers)
                        .map(Player::getUniqueId).toList();
                socketClient.write(SimulatorPlugin.NAMESPACE,
                        new ArenaPlayersPayload(eventId, players, hiding, arena.config.get().getMaxPlayers()));
                log.info("Arena registration closed. eventId={}, players={}", eventId, players.size());
            }
        });
    }

    private static boolean hidesPlayers(Player player) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        return simulatorPlayer != null && simulatorPlayer.getSettings().isHidePlayers();
    }

    private void onRefused(ArenaPlayersPayload payload) {
        Arena arena = arenas.get(payload.getEventId());
        if (arena == null || payload.getRefusal() == null) {
            return;
        }

        ArenaEventConfig config = arena.config.get();
        String message = payload.getRefusal() == ArenaPlayersPayload.Refusal.NOT_ENOUGH_PLAYERS
                ? config.getNotEnoughPlayersMessage()
                : config.getUnavailableMessage();
        for (UUID playerId : payload.getPlayers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                messenger.send(player, message);
            }
        }
    }

    // ---------------------------------------------------------------- results

    private void announce(ArenaWinnersPayload payload) {
        Arena arena = arenas.get(payload.getEventId());
        if (arena == null || arena.config.get().getWinnerMessage().isEmpty()) {
            return;
        }

        ArenaEventConfig config = arena.config.get();
        for (String winner : payload.getWinners()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                messenger.sendLong(player, config.getResultsDuration(), config.getWinnerMessage(), winner);
            }
        }
    }

    /**
     * Gives the player what they earned in the arenas since the last claim.
     */
    public void claimRewards(UUID playerId) {
        socketClient.<ArenaRewardsPayload>writeAndAwaitResponse(
                        SimulatorPlugin.NAMESPACE, new ArenaRewardsPayload(playerId))
                .thenAccept(response -> MinecraftServer.SERVER.postToMainThread(
                        () -> reward(playerId, response.getPlacements())))
                .exceptionally(e -> {
                    log.warn("Failed to claim arena rewards. playerId={}, message={}", playerId, e.getMessage());
                    return null;
                });
    }

    private void reward(UUID playerId, List<ArenaRewardsPayload.Placement> placements) {
        if (placements == null || placements.isEmpty()) {
            return;
        }

        Player player = Bukkit.getPlayer(playerId);
        SimulatorPlayer simulatorPlayer = player == null ? null : player.getBungeePlayer();
        if (simulatorPlayer == null) {
            // The service has removed them already, so they have to be saved again.
            placements.forEach(placement -> socketClient.write(SimulatorPlugin.NAMESPACE, new ArenaResultPayload(
                    placement.getEventId(), Map.of(playerId, placement.getOutcome()), List.of())));
            return;
        }

        for (ArenaRewardsPayload.Placement placement : placements) {
            Arena arena = arenas.get(placement.getEventId());
            if (arena == null) {
                log.warn("No arena event for the rewards. playerId={}, eventId={}", playerId, placement.getEventId());
                continue;
            }
            give(simulatorPlayer, arena.config.get(), placement.getOutcome());
            log.info("Gave arena rewards. playerId={}, eventId={}, outcome={}",
                    playerId, placement.getEventId(), placement.getOutcome());
        }
    }

    private void give(SimulatorPlayer player, ArenaEventConfig config, ArenaOutcome outcome) {
        if (outcome.isParticipation() && !config.getParticipationRewards().isEmpty()) {
            rewardService.reward(config.getParticipationRewards(), player);
        }
        List<Reward> placed = config.getRewards().get(outcome.getPlace());
        if (placed != null) {
            rewardService.reward(placed, player);
        }
    }

    /**
     * Takes a leaving player off the lists.
     */
    public void leave(Player player) {
        arenas.values().forEach(arena -> arena.registration.leave(player));
    }

    public void shutdown() {
        tickTask.cancel();
        arenas.values().forEach(arena -> arena.registration.clear());
    }

}

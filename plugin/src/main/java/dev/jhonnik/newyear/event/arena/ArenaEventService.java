package dev.jhonnik.newyear.event.arena;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseRouletteItemService;
import dev.jhonnik.newyear.abuse.AbuseSnapshot;
import dev.jhonnik.newyear.abuse.arena.ArenaLoading;
import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.abuse.arena.ArenaPlayersPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRewardsAckPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRewardsPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaWinnersPayload;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.jhonnik.newyear.event.arena.config.ArenaEventConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.loadingscreen.ILoadingScreenManager;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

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
    private final AbuseRouletteItemService rouletteItems;
    private final ArenaMessenger messenger = new ArenaMessenger();
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final BiConsumer<RealmId, ArenaPlayersPayload> refusalListener = (_, payload) ->
            MinecraftServer.SERVER.postToMainThread(() -> onRefused(payload));
    private final BiConsumer<RealmId, ArenaWinnersPayload> winnersListener = (_, payload) ->
            MinecraftServer.SERVER.postToMainThread(() -> announce(payload));

    public ArenaEventService(List<ConfigSupplier<ArenaEventConfig>> configs,
                              RewardService rewardService,
                              AbuseClientService abuseService,
                              ISocketClient socketClient,
                              AbuseRouletteItemService rouletteItems) {
        this.rewardService = rewardService;
        this.abuseService = abuseService;
        this.socketClient = socketClient;
        this.rouletteItems = rouletteItems;
        for (ConfigSupplier<ArenaEventConfig> config : configs) {
            arenas.put(config.get().getEventId(),
                    new Arena(config, new ArenaRegistration(abuseService, messenger)));
        }

        listen();
        abuseService.addStateListener(this::onAbuseState);
    }

    private void listen() {
        socketClient.registerCapabilities(
                capability(ArenaPlayersPayload.class),
                capability(ArenaWinnersPayload.class),
                capability(ArenaRewardsPayload.class),
                capability(ArenaRewardsAckPayload.class)
        );
        socketClient.addListener(ArenaPlayersPayload.class, refusalListener);
        socketClient.addListener(ArenaWinnersPayload.class, winnersListener);
    }

    private static Capability capability(Class<?> payload) {
        return Capability.builder()
                .className(payload.getName())
                .namespace(SimulatorPlugin.NAMESPACE)
                .notification(true)
                .build();
    }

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

    /**
     * Closes the registrations that are over, once a second.
     */
    public void tick() {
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
                showLoading(registered);
                socketClient.write(SimulatorPlugin.NAMESPACE,
                        new ArenaPlayersPayload(eventId, players, hiding, arena.config.get().getMaxPlayers()));
                log.info("Arena registration closed. eventId={}, players={}", eventId, players.size());
            }
        });
    }

    /**
     * The players do not leave at once: the loading screen covers the wait before the move.
     */
    private static void showLoading(List<Player> players) {
        ILoadingScreenManager loading = Wada.get().getLoadingScreenManager();
        loading.show(players, ArenaLoading.ICON);
        loading.updateProgress(SimulatorI18n.of(NewYearI18n.ARENA_LOADING_CONNECTING), ArenaLoading.CONNECTING,
                players);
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
                Wada.get().getLoadingScreenManager().remove(player);
                messenger.send(player, message);
            }
        }
    }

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
                .thenAccept(response -> MinecraftServer.SERVER.postToMainThread(() -> reward(response)))
                .exceptionally(e -> {
                    log.warn("Failed to claim arena rewards. playerId={}, message={}", playerId, e.getMessage());
                    return null;
                });
    }

    private void reward(ArenaRewardsPayload claim) {
        List<ArenaRewardsPayload.Placement> placements = claim.getPlacements();
        if (placements == null || placements.isEmpty()) {
            return;
        }

        UUID playerId = claim.getPlayerId();
        Player player = Bukkit.getPlayer(playerId);
        NewYearPlayer newYearPlayer = player == null ? null : player.getBungeePlayer();
        if (newYearPlayer == null) {
            acknowledge(claim, false);
            return;
        }

        for (ArenaRewardsPayload.Placement placement : placements) {
            if (placement.isRouletteRefund()) {
                rouletteItems.give(newYearPlayer, 1);
                log.info("Returned a roulette item. playerId={}", playerId);
                continue;
            }
            Arena arena = arenas.get(placement.getEventId());
            if (arena == null) {
                log.warn("No arena event for the rewards. playerId={}, eventId={}", playerId, placement.getEventId());
                continue;
            }
            give(newYearPlayer, arena.config.get(), placement.getOutcome());
            log.info("Gave arena rewards. playerId={}, eventId={}, outcome={}",
                    playerId, placement.getEventId(), placement.getOutcome());
        }
        acknowledge(claim, true);
    }

    private void acknowledge(ArenaRewardsPayload claim, boolean delivered) {
        socketClient.write(SimulatorPlugin.NAMESPACE,
                new ArenaRewardsAckPayload(claim.getPlayerId(), claim.getClaimId(), delivered));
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
        socketClient.removeListener(ArenaPlayersPayload.class, refusalListener);
        socketClient.removeListener(ArenaWinnersPayload.class, winnersListener);
        arenas.values().forEach(arena -> arena.registration.clear());
    }

}

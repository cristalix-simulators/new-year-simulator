package dev.jhonnik.newyear.event.arena;

import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.abuse.AbuseArenaPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaLoading;
import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.abuse.arena.ArenaResultPayload;
import dev.jhonnik.newyear.event.arena.player.ArenaPlayer;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.arena.GameState;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.loadingscreen.ILoadingScreenManager;
import java.util.Objects;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import ru.cristalix.core.event.EventContext;
import ru.cristalix.core.multiarena.ArenaData;
import ru.cristalix.core.multiarena.ArenaStatus;
import ru.cristalix.core.realm.RealmId;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The life of an arena game, the same for every event: the players arrive from the game servers behind a loading
 * screen, read the briefing, the arena counts down, the game runs, its outcomes go to the abuse service and everybody goes back to their server.
 * A subclass registers the module of its game and runs it.
 *
 * <p>The abuse service is told that the arena started and ended, so the abuse lasts as long as the game.
 */
@Slf4j
public abstract class NewYearArena<M extends NewYearArenaMetadata> extends EventArena<M> {

    private static final long TICKS_PER_SECOND = 20;
    /**
     * Time for the transfer of the players before the arena is closed.
     */
    private static final long CLOSE_DELAY_TICKS = 5 * TICKS_PER_SECOND;
    private static final long HUD_PERIOD_TICKS = 10;
    /**
     * The last seconds of the countdown are heard.
     */
    private static final int BEEPS = 3;
    private static final long GO_MILLIS = 1500;
    /**
     * With this share of the expected players ready, the rest get only a short while: a lost transfer must not keep
     * everybody waiting.
     */
    private static final double ENOUGH_PLAYERS = 0.75;
    private static final long LATE_PLAYERS_MILLIS = 15_000;
    /**
     * The client runs the clock by itself, a new state is needed only when the end moves by more than this.
     */
    private static final long CLOCK_TOLERANCE_MILLIS = 1000;

    private record SentHud(ArenaPayload.Hud hud, long endsAt) {
    }

    private enum Phase {
        WAITING(ArenaPayload.PHASE_WAITING),
        BRIEFING(ArenaPayload.PHASE_BRIEFING),
        LAUNCH(ArenaPayload.PHASE_LAUNCH),
        PLAYING(ArenaPayload.PHASE_PLAYING);

        private final String id;

        Phase(String id) {
            this.id = id;
        }
    }

    protected final ArenaServices services;
    private final ArenaMessageService messageService;
    @Getter
    private final ArenaMessenger messenger;

    /**
     * The players whose client is ready for messages.
     */
    private final Set<UUID> ready = new HashSet<>();
    private final Map<UUID, SentHud> sentHuds = new HashMap<>();
    private List<ArenaPayload.Participant> sentParticipants = List.of();
    private ArenaGame game;
    private Phase phase = Phase.WAITING;
    private long phaseEnd;
    private long phaseMillis;
    private boolean ended;
    private boolean endSignalled;

    protected NewYearArena(ArenaServices services, ArenaData data) {
        super(services.plugin(), data, services.objectMapper());
        this.services = services;
        this.messageService = new ArenaMessageService(this, services.plugin(), services.objectMapper());
        this.messenger = new ArenaMessenger(messageService);
    }

    /**
     * The life of the arena with this game.
     */
    protected final void run(ArenaGame game) {
        this.game = game;
        setSpawnLocation(game.getSpawnLocation());
        subscribe();

        setPhase(Phase.WAITING, game.getArrivalTimeout().toMillis());
        getContext().every(TICKS_PER_SECOND, task -> second());
        getContext().every(HUD_PERIOD_TICKS, task -> {
            if (phase == Phase.PLAYING && !ended) {
                getPlayers().forEach(this::sendHud);
            }
        });

        signal(true);
        registerModule(new AppModule() {
            @Override
            public void destroy() {
                // Also when the arena is closed from outside, the abuse must not wait for it.
                signalEnd();
            }
        });
    }

    private void subscribe() {
        EventContext context = getContext();
        context.cancel(FoodLevelChangeEvent.class);
        // Ice and snow of the arenas stay as they were built.
        context.cancel(BlockFadeEvent.class);
        context.cancel(InventoryClickEvent.class);
        context.cancel(InventoryDragEvent.class);
        context.cancel(PlayerDropItemEvent.class);
        context.cancel(PlayerSwapHandItemsEvent.class);
        // Nobody is hurt on the arenas in any phase, from the briefing on: the games push and freeze, they do not
        // wound, and the players must not hit each other while they wait.
        context.subscribe(EntityDamageEvent.class, event -> {
            if (event.getEntity() instanceof Player) {
                event.setCancelled(true);
            }
        });
        context.subscribe(PlayerJoinEvent.class, event -> join(event.getPlayer()));
        context.subscribe(ModLoadedEvent.class, event -> {
            ready.add(event.getPlayer().getUniqueId());
            sentHuds.remove(event.getPlayer().getUniqueId());
            finishLoading(event.getPlayer());
            sendBriefing(event.getPlayer(), participants());
            if (phase != Phase.WAITING) {
                game.onLateClient(event.getPlayer());
            }
        });
        context.subscribe(PlayerQuitEvent.class, event -> {
            ready.remove(event.getPlayer().getUniqueId());
            sentHuds.remove(event.getPlayer().getUniqueId());
            game.leave(event.getPlayer());
            if (phase != Phase.WAITING && getPlayers().stream().allMatch(event.getPlayer()::equals)) {
                end(Duration.ZERO);
            }
        });
    }

    /**
     * The loading screen is already open on the game server, but not for a player who came another way.
     */
    private void startLoading(Player player) {
        ILoadingScreenManager loading = Wada.get().getLoadingScreenManager();
        loading.show(player, ArenaLoading.ICON);
        loading.updateProgress(ArenaLoading.CONNECTING_TEXT, ArenaLoading.CONNECTING, player);
    }

    private void finishLoading(Player player) {
        ILoadingScreenManager loading = Wada.get().getLoadingScreenManager();
        loading.updateProgress(ArenaLoading.READY_TEXT, ArenaLoading.READY, player);
        loading.remove(player);
    }

    private void join(Player player) {
        startLoading(player);
        player.setBungeePlayer(new ArenaPlayer(player.getUniqueId()));
        player.getInventory().clear();
        player.setHealth(player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        messenger.resolveName(player);
        if (phase != Phase.WAITING) {
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(game.getSpectatorLocation());
        } else {
            player.setGameMode(GameMode.ADVENTURE);
            player.teleport(getSpawnLocation());
        }
    }

    /**
     * Once a second: the wait for the players, and the list of them for everybody until the start.
     */
    private void second() {
        if (ended || phase == Phase.PLAYING) {
            return;
        }
        if (phase == Phase.WAITING) {
            long now = System.currentTimeMillis();
            if (ready.size() >= expectedPlayers() || now >= phaseEnd) {
                brief();
                return;
            }
            if (ready.size() >= Math.ceil(expectedPlayers() * ENOUGH_PLAYERS) && phaseEnd - now > LATE_PLAYERS_MILLIS) {
                setPhase(Phase.WAITING, LATE_PLAYERS_MILLIS);
                broadcastBriefing();
                return;
            }
        }
        if (!participants().equals(sentParticipants)) {
            broadcastBriefing();
        }
    }

    private void brief() {
        List<Player> players = new ArrayList<>(getPlayers());
        if (players.isEmpty()) {
            log.warn("Nobody arrived at the arena. type={}", getData().getInfo().getType());
            end(Duration.ZERO);
            return;
        }
        setStatus(ArenaStatus.STARTED);
        setGameState(GameState.STARTED);
        long millis = game.getBriefingDuration().toMillis();
        setPhase(Phase.BRIEFING, millis);
        game.prepare(players);
        broadcastBriefing();
        later(millis, this::launch);
    }

    private void launch() {
        long millis = game.getLaunchDuration().toMillis();
        setPhase(Phase.LAUNCH, millis);
        broadcastBriefing();
        for (int left = BEEPS; left > 0; left--) {
            float pitch = 1.3f - 0.2f * left;
            long at = millis - left * 1000L;
            if (at >= 0) {
                later(at, () -> sound(Sound.BLOCK_NOTE_PLING, pitch));
            }
        }
        later(millis, this::play);
    }

    private void play() {
        setPhase(Phase.PLAYING, 0);
        broadcastBriefing();
        game.start();
        sound(Sound.BLOCK_NOTE_PLING, 1.8f);
        banner(getPlayers(), NewYearI18n.ARENA_GO, ArenaPayload.STYLE_GOOD, Duration.ofMillis(GO_MILLIS));
        getPlayers().forEach(this::sendHud);
    }

    private void setPhase(Phase next, long millis) {
        phase = next;
        phaseMillis = millis;
        phaseEnd = System.currentTimeMillis() + millis;
    }

    private void later(long millis, Runnable action) {
        getContext().after(Math.max(1, millis / 50), task -> {
            if (!ended) {
                action.run();
            }
        });
    }

    private int expectedPlayers() {
        return getEventMetadata().getBackRealms().size();
    }

    private void sound(Sound sound, float pitch) {
        getPlayers().forEach(player -> player.playSound(player.getLocation(), sound, 1f, pitch));
    }

    private void broadcastBriefing() {
        sentParticipants = participants();
        getPlayers().forEach(player -> sendBriefing(player, sentParticipants));
    }

    private List<ArenaPayload.Participant> participants() {
        return getPlayers().stream()
                .map(player -> new ArenaPayload.Participant(player.getUniqueId(),
                        messenger.displayName(player.getUniqueId())))
                .sorted(Comparator.comparing(ArenaPayload.Participant::getName))
                .toList();
    }

    private void sendBriefing(Player player, List<ArenaPayload.Participant> participants) {
        if (!ready.contains(player.getUniqueId())) {
            return;
        }
        messageService.send(player, ArenaPayload.BRIEFING, new ArenaPayload.Briefing(phase.id,
                Math.max(0, phaseEnd - System.currentTimeMillis()), phaseMillis, game.getGuide(),
                participants, Math.max(expectedPlayers(), participants.size())));
    }

    /**
     * Sends the state of the running game at once, for a change that should not wait for the next regular one.
     * Nothing goes out while the player already has this state.
     */
    public final void sendHud(Player player) {
        if (phase != Phase.PLAYING || ended || !ready.contains(player.getUniqueId())) {
            return;
        }
        ArenaPayload.Hud hud = game.getHud(player);
        if (hud == null) {
            return;
        }
        long endsAt = hud.getTimeLeft() <= 0 ? 0 : System.currentTimeMillis() + hud.getTimeLeft();
        SentHud sent = sentHuds.get(player.getUniqueId());
        if (sent != null && Math.abs(sent.endsAt() - endsAt) < CLOCK_TOLERANCE_MILLIS && sameState(sent.hud(), hud)) {
            return;
        }
        sentHuds.put(player.getUniqueId(), new SentHud(hud, endsAt));
        messageService.send(player, ArenaPayload.HUD, hud);
    }

    private static boolean sameState(ArenaPayload.Hud first, ArenaPayload.Hud second) {
        return Objects.equals(first.getHeadline(), second.getHeadline())
                && Objects.equals(first.getStandings(), second.getStandings())
                && Objects.equals(first.getStats(), second.getStats())
                && Objects.equals(first.getNote(), second.getNote());
    }

    public final void banner(Iterable<Player> players, String text, String style, Duration duration) {
        ArenaPayload.Banner payload = new ArenaPayload.Banner(text, style, duration.toMillis());
        players.forEach(player -> messageService.send(player, ArenaPayload.BANNER, payload));
    }

    public final void sendResults(Player player, ArenaPayload.Results results) {
        messageService.send(player, ArenaPayload.RESULTS, results);
    }

    /**
     * Sends what the game decided to the abuse service: it keeps the outcomes for the rewards and tells the game
     * servers about the winners.
     *
     * @param outcomes player id to what the player earned
     * @param winners  formatted nicknames of the winners to tell everybody about
     */
    public final void report(Map<UUID, ArenaOutcome> outcomes, List<String> winners) {
        if (!outcomes.isEmpty() || !winners.isEmpty()) {
            services.socketClient().write(SimulatorPlugin.NAMESPACE,
                    new ArenaResultPayload(getData().getInfo().getType(), outcomes, winners));
        }
    }

    /**
     * Ends the game: the players go back after the pause and the arena closes.
     */
    public final void end(Duration pause) {
        if (ended) {
            return;
        }
        ended = true;
        setGameState(GameState.ENDED);
        // Without a pause the game never took place.
        if (!pause.isZero()) {
            getPlayers().forEach(player -> ArenaSounds.play(player, NewYearSound.EVENT_END, 0.7f, 1f));
        }
        getContext().after(Math.max(1, pause.toMillis() / 50), task -> {
            sendBack();
            getContext().after(CLOSE_DELAY_TICKS, closing -> close());
        });
    }

    private void sendBack() {
        Map<String, List<UUID>> byRealm = new HashMap<>();
        for (Player player : getPlayers()) {
            String realm = getEventMetadata().getBackRealms().get(player.getUniqueId());
            if (realm == null) {
                log.warn("No realm to send the player back to. playerId={}", player.getUniqueId());
                continue;
            }
            byRealm.computeIfAbsent(realm, name -> new ArrayList<>()).add(player.getUniqueId());
        }
        byRealm.forEach((realm, players) -> services.transferService().transferBatch(players, RealmId.of(realm)));
    }

    public final MessageService getMessageService() {
        return messageService;
    }

    public final List<Player> onlinePlayers(Iterable<UUID> ids) {
        List<Player> players = new ArrayList<>();
        for (UUID id : ids) {
            Player player = getPlayersMap().get(id);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    private void signalEnd() {
        if (!endSignalled) {
            endSignalled = true;
            signal(false);
        }
    }

    private void signal(boolean started) {
        services.socketClient().write(SimulatorPlugin.NAMESPACE,
                new AbuseArenaPayload(getData().getInfo().getType(), started));
    }

}

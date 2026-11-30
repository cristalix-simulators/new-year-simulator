package dev.jhonnik.newyear.abuse.event.sumo;

import dev.jhonnik.newyear.abuse.AbuseArenaPayload;
import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseSnapshot;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.map.IMapService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Snowball sumo on the game server. An arena abuse opens a registration, when it closes the players are taken to the
 * arena map, the platform shrinks every few seconds, snowballs push players away, whoever falls off is out and the
 * last one standing wins. Afterwards everybody goes back to the spawn of their world.
 *
 * <p>The map and the platform are in {@link SnowSumoArena}, the bookkeeping of a round in {@link SnowSumoRound},
 * messages and nicknames in {@link SnowSumoMessenger}. All of it runs on the main thread. The service stays idle
 * when the arena is disabled or its map is missing.
 */
@Slf4j
public class SnowSumoService {

    private enum State {
        IDLE, REGISTRATION, COUNTDOWN, RUNNING, ENDING
    }

    private final ConfigSupplier<SnowSumoConfig> config;
    private final RewardService rewardService;
    private final AbuseClientService abuseService;
    private final SimulatorWorldService worldService;
    private final Plugin plugin;
    private final List<BukkitTask> tasks = new ArrayList<>();
    private final SnowSumoArena arena = new SnowSumoArena();
    private final SnowSumoMessenger messenger = new SnowSumoMessenger();

    private State state = State.IDLE;
    private final Set<UUID> registered = new LinkedHashSet<>();
    private SnowSumoRound round = new SnowSumoRound();
    /**
     * Whether the abuse service was told that a game of this server started, so it is told about the end once.
     */
    private boolean gameSignalled;

    private long registrationEnd;
    private long countdownEnd;
    private long lastCountdownSecond;
    private long gameEnd;
    private long endingEnd;
    private long nextShrink;
    private boolean warned;

    public SnowSumoService(Plugin plugin,
                           ConfigSupplier<SnowSumoConfig> config,
                           IMapService mapService,
                           RewardService rewardService,
                           AbuseClientService abuseService,
                           SimulatorWorldService worldService) {
        this.plugin = plugin;
        this.config = config;
        this.rewardService = rewardService;
        this.abuseService = abuseService;
        this.worldService = worldService;

        arena.load(config.get(), mapService);
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::checkFallen, 5L, 5L));
        abuseService.addStateListener(this::onAbuseState);
    }

    // ---------------------------------------------------------------- registration

    /**
     * Opens the registration when an arena abuse of this arena starts.
     */
    private void onAbuseState(AbuseSnapshot snapshot) {
        if (!arena.isAvailable() || state != State.IDLE
                || !snapshot.active() || snapshot.getEndTime() <= System.currentTimeMillis()) {
            return;
        }

        String arenaId = config.get().getArenaId();
        AbuseProperties active = abuseService.getActive().orElse(null);
        if (active != null && arenaId.equals(active.getEventId())) {
            registered.clear();
            registrationEnd = snapshot.getEndTime();
            state = State.REGISTRATION;
            broadcastCounts();
            log.info("Snow sumo registration opened. arenaId={}", arenaId);
        }
    }

    /**
     * Puts the player on the list or takes them off it, and tells their popup what the server now knows. Joining
     * and leaving are shown by the popup only, only refusals go to the player.
     */
    public void register(Player player, String arenaId, boolean register) {
        SnowSumoConfig current = config.get();
        UUID id = player.getUniqueId();
        log.info("Snow sumo registration request. playerId={}, register={}, state={}", id, register, state);
        if (!current.getArenaId().equals(arenaId)) {
            return;
        }
        if (!arena.isAvailable()) {
            messenger.send(player, current.getUnavailableMessage());
            return;
        }
        if (state != State.REGISTRATION) {
            messenger.send(player, current.getClosedMessage());
            return;
        }

        if (!register) {
            registered.remove(id);
        } else {
            registered.add(id);
        }
        abuseService.setInviteRegistered(player, registered.contains(id));
        broadcastCounts();
    }

    /**
     * Everybody sees how many players are on the list. Anybody can register, there is no limit.
     */
    private void broadcastCounts() {
        abuseService.updateInviteCounts(registered.size());
    }

    // ---------------------------------------------------------------- queries for the listener

    /**
     * The game servers cancel every interaction of players, this lets a player of a running round throw snowballs.
     */
    public boolean canThrow(Player player) {
        return state == State.RUNNING && round.isAlive(player.getUniqueId());
    }

    public boolean isParticipant(Player player) {
        return round.isParticipant(player.getUniqueId());
    }

    // ---------------------------------------------------------------- the round

    /**
     * Once a second.
     */
    private void tick() {
        long now = System.currentTimeMillis();
        switch (state) {
            case REGISTRATION -> {
                if (now >= registrationEnd) {
                    closeRegistration();
                }
            }
            case COUNTDOWN -> countdown(now);
            case RUNNING -> run(now);
            case ENDING -> {
                if (now >= endingEnd) {
                    endRound();
                }
            }
            default -> {
            }
        }
    }

    private void closeRegistration() {
        SnowSumoConfig current = config.get();
        List<Player> players = onlinePlayers(registered);
        registered.clear();

        if (players.size() < current.getMinPlayers()) {
            messenger.send(players, current.getNotEnoughPlayersMessage());
            state = State.IDLE;
            log.info("Snow sumo cancelled, not enough players. players={}", players.size());
            return;
        }

        round = new SnowSumoRound();
        for (Player player : players) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            round.join(player.getUniqueId(), simulatorPlayer == null ? null : simulatorPlayer.getCurrentWorld());
            toArena(player, current);
            messenger.resolveName(player);
        }

        state = State.COUNTDOWN;
        countdownEnd = System.currentTimeMillis() + current.getPrepareDuration().toMillis();
        lastCountdownSecond = -1;
        signalAbuseService(true);
        gameSignalled = true;
        log.info("Snow sumo countdown. players={}", players.size());
    }

    private void toArena(Player player, SnowSumoConfig current) {
        player.getInventory().clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.setHealth(player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.teleport(arena.spawnAround(current.getSpawnSpread()));
        // Changing the world cleared the current world of the player, the core listeners need one.
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer != null) {
            simulatorPlayer.setCurrentWorld(arena.getSimulatorWorld());
        }
    }

    private void countdown(long now) {
        if (now >= countdownEnd) {
            startGame(now);
            return;
        }

        long left = (countdownEnd - now + 999) / 1000;
        if (left == lastCountdownSecond) {
            return;
        }
        lastCountdownSecond = left;
        for (Player player : onlinePlayers(round.getParticipants())) {
            player.sendTitle("§e" + left, "", 0, 25, 5);
        }
    }

    private void startGame(long now) {
        SnowSumoConfig current = config.get();
        state = State.RUNNING;
        round.start();
        round.setRadius(Math.max(current.getMinRadius(),
                current.getRadius() > 0 ? current.getRadius() : arena.measureRadius()));
        nextShrink = now + current.getShrinkInterval().toMillis();
        gameEnd = now + current.getGameDuration().toMillis();
        warned = false;
        for (Player player : onlinePlayers(round.getParticipants())) {
            giveSnowballs(player, current);
            player.getInventory().setHeldItemSlot(0);
        }
        log.info("Snow sumo started. players={}, radius={}", round.getStartPlayers(), round.getRadius());
    }

    private void run(long now) {
        SnowSumoConfig current = config.get();
        if (now >= gameEnd) {
            finish(now);
            return;
        }

        for (Player player : onlinePlayers(round.getAlive())) {
            giveSnowballs(player, current);
        }

        double radius = round.getRadius();
        if (radius <= current.getMinRadius()) {
            return;
        }
        double nextRadius = Math.max(current.getMinRadius(), radius - current.getShrinkStep());
        if (!warned && now >= nextShrink - current.getShrinkWarning().toMillis()) {
            warned = true;
            messenger.send(onlinePlayers(round.getParticipants()), current.getShrinkWarningMessage(), Math.round(nextRadius));
        }
        if (now >= nextShrink) {
            arena.removeRing(radius, nextRadius, current.getPlatformDepth(), current.getPlatformHeight());
            round.setRadius(nextRadius);
            messenger.send(onlinePlayers(round.getParticipants()), current.getShrinkMessage(), Math.round(nextRadius));
            log.info("Snow sumo shrunk. radius={}", nextRadius);
            nextShrink = now + current.getShrinkInterval().toMillis();
            warned = false;
        }
    }

    /**
     * A few times a second: players who fell off the platform are out.
     */
    private void checkFallen() {
        if (state != State.RUNNING) {
            return;
        }

        double limit = arena.fallLimit(config.get().getFallDepth());
        for (Player player : onlinePlayers(round.getAlive())) {
            if (player.getLocation().getY() < limit) {
                eliminate(player.getUniqueId(), player);
            }
        }
    }

    public void onThrow(Player shooter) {
        if (!canThrow(shooter)) {
            return;
        }

        SnowSumoConfig current = config.get();
        shooter.setCooldown(Material.SNOW_BALL, current.getThrowCooldownTicks());
        // The thrown snowball is gone from the stack, put it back right after the throw.
        Bukkit.getScheduler().runTask(plugin, () -> giveSnowballs(shooter, current));
    }

    public void onHit(Snowball snowball, Player shooter, Player target) {
        if (state != State.RUNNING || target.equals(shooter) || !round.isAlive(target.getUniqueId())) {
            return;
        }

        SnowSumoConfig current = config.get();
        Vector push = snowball.getVelocity().clone().setY(0);
        if (push.lengthSquared() == 0) {
            push = shooter.getLocation().getDirection().setY(0);
        }
        push.normalize().multiply(current.getKnockbackHorizontal()).setY(current.getKnockbackVertical());
        target.setVelocity(push);
        round.hit(target.getUniqueId(), shooter.getUniqueId(), System.currentTimeMillis());
    }

    /**
     * A leaving player is out and goes back before the server saves them in the arena.
     */
    public void onQuit(Player player) {
        UUID id = player.getUniqueId();
        if (registered.remove(id) && state == State.REGISTRATION) {
            broadcastCounts();
        }
        if (!round.isParticipant(id)) {
            return;
        }

        if (state == State.RUNNING && round.isAlive(id)) {
            eliminate(id, null);
        }
        restore(player);
        round.leave(id);
        if (round.isEmpty() && state != State.REGISTRATION) {
            // Everybody left, nothing to wait for.
            endRound();
        }
    }

    private void eliminate(UUID id, Player player) {
        SnowSumoConfig current = config.get();
        UUID pusher = round.eliminate(id, System.currentTimeMillis(), current.getLastHitWindow().toMillis());
        if (player != null) {
            spectate(player, current);
        }

        List<Player> participants = onlinePlayers(round.getParticipants());
        if (pusher != null) {
            messenger.send(participants, current.getEliminatedByMessage(),
                    messenger.displayName(pusher), messenger.displayName(id));
        } else {
            messenger.send(participants, current.getEliminatedMessage(), messenger.displayName(id));
        }

        if (round.getStartPlayers() >= current.getMinPlayersToEnd() && round.aliveCount() <= 1) {
            finish(System.currentTimeMillis());
        }
    }

    private void finish(long now) {
        if (state != State.RUNNING) {
            return;
        }

        SnowSumoConfig current = config.get();
        List<UUID> ranking = round.ranking();
        announceResults(current, ranking);
        giveRewards(current, ranking);

        state = State.ENDING;
        endingEnd = now + current.getEndDuration().toMillis();
        log.info("Snow sumo finished. players={}", round.getStartPlayers());
    }

    /**
     * The winner goes to everybody on the server, the table of the best three and the own place to the players of
     * the round. They stay on the screen long enough to be read.
     */
    private void announceResults(SnowSumoConfig current, List<UUID> ranking) {
        for (UUID winnerId : round.getAlive()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                messenger.sendLong(online, current.getResultsDuration(), current.getWinnerMessage(),
                        messenger.displayName(winnerId));
            }
        }

        for (Player player : onlinePlayers(round.getParticipants())) {
            messenger.sendLong(player, current.getResultsDuration(), current.getResultsHeaderMessage());
            for (int place = 1; place <= Math.min(3, ranking.size()); place++) {
                UUID id = ranking.get(place - 1);
                messenger.sendLong(player, current.getResultsDuration(), current.getResultsPlaceMessage(),
                        place, messenger.displayName(id), round.knockouts(id));
            }

            int own = ranking.indexOf(player.getUniqueId()) + 1;
            if (own > 3) {
                messenger.sendLong(player, current.getResultsDuration(), current.getResultsYouMessage(), own);
            }
        }
    }

    private void giveRewards(SnowSumoConfig current, List<UUID> ranking) {
        for (int place = 1; place <= ranking.size(); place++) {
            List<Reward> rewards = current.getRewards().get(place);
            Player player = Bukkit.getPlayer(ranking.get(place - 1));
            SimulatorPlayer simulatorPlayer = player == null ? null : player.getBungeePlayer();
            if (rewards != null && simulatorPlayer != null) {
                rewardService.reward(rewards, simulatorPlayer);
            }
        }
    }

    /**
     * Brings everybody back and gets the arena ready for the next round, whatever state the round is in.
     */
    private void endRound() {
        for (Player player : onlinePlayers(round.getParticipants())) {
            restore(player);
        }

        round = new SnowSumoRound();
        registered.clear();
        messenger.clearNames();
        arena.restorePlatform();
        state = State.IDLE;
        if (gameSignalled) {
            gameSignalled = false;
            signalAbuseService(false);
        }
    }

    /**
     * Server stop: nobody may stay in the arena.
     */
    public void shutdown() {
        tasks.forEach(BukkitTask::cancel);
        endRound();
    }

    // ---------------------------------------------------------------- players

    /**
     * Takes the player back to the spawn of the world they came from. Nothing else is kept: the inventory and the
     * rest are not meaningful in this game, the game mode is the same everywhere.
     */
    private void restore(Player player) {
        SimulatorWorld origin = round.getOrigin(player.getUniqueId());
        if (origin == null) {
            origin = worldService.getStartingWorld();
        }

        player.getInventory().clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.teleport(origin.getMap().requirePoint("spawn").getAdjustedLocation());
    }

    private void spectate(Player player, SnowSumoConfig current) {
        player.getInventory().clear();
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(arena.spectatorLocation(current.getSpectatorHeight()));
    }

    private void giveSnowballs(Player player, SnowSumoConfig current) {
        player.getInventory().setItem(0, new ItemStack(Material.SNOW_BALL, current.getSnowballs()));
    }

    private static List<Player> onlinePlayers(Iterable<UUID> ids) {
        List<Player> players = new ArrayList<>();
        for (UUID id : ids) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    /**
     * Tells the abuse service that an arena game started or ended. Best effort: a failure must never break the game.
     */
    private void signalAbuseService(boolean started) {
        try {
            CoreApi.get().getSocketClient().write(
                    SimulatorPlugin.NAMESPACE, new AbuseArenaPayload(config.get().getArenaId(), started));
        } catch (Exception e) {
            log.error("Failed to send arena signal. started={}", started, e);
        }
    }

}

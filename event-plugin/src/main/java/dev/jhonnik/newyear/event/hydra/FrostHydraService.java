package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaKeys;
import dev.jhonnik.newyear.event.arena.ArenaMessenger;
import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.arena.ArenaStandings;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The fight against the frost hydra. The arrived players fight it together, what they earned depends on their points.
 * The fight itself is in {@link FrostHydraFight}.
 */
@Slf4j
public class FrostHydraService implements ArenaGame {

    private static final int STANDING_ROWS = 5;
    private static final double SPECTATOR_HEIGHT = 12;

    private final NewYearArena<?> arena;
    private final ArenaMessenger messenger;
    private final MessageService messageService;
    private final ConfigSupplier<FrostHydraConfig> config;
    private final FrostHydraMap map;
    /**
     * The players who wait for the start of the fight.
     */
    private final List<Fighter> arrived = new ArrayList<>();
    private FrostHydraFight fight;
    private boolean victory;

    public FrostHydraService(NewYearArena<?> arena, FrostHydraMap map, ConfigSupplier<FrostHydraConfig> config) {
        this.arena = arena;
        this.messenger = arena.getMessenger();
        this.messageService = arena.getMessageService();
        this.map = map;
        this.config = config;
    }

    @Override
    public Location getSpawnLocation() {
        return map.getPlayerSpawn();
    }

    @Override
    public Location getSpectatorLocation() {
        return map.getPlayerSpawn().add(0, SPECTATOR_HEIGHT, 0);
    }

    @Override
    public Duration getArrivalTimeout() {
        return config.get().getArrivalTimeout();
    }

    @Override
    public Duration getBriefingDuration() {
        return config.get().getPrepareDuration();
    }

    @Override
    public Duration getLaunchDuration() {
        return config.get().getLaunchDuration();
    }

    @Override
    public ArenaPayload.Guide getGuide() {
        List<String> rules = List.of(
                NewYearI18n.FROST_HYDRA_GUIDE_FROST,
                NewYearI18n.FROST_HYDRA_GUIDE_ZONES,
                NewYearI18n.FROST_HYDRA_GUIDE_ELVES,
                NewYearI18n.FROST_HYDRA_GUIDE_GIFTS);
        List<ArenaPayload.Control> controls = List.of(
                new ArenaPayload.Control(List.of(NewYearI18n.ARENA_KEY_USE), NewYearI18n.FROST_HYDRA_CONTROL_THROW),
                new ArenaPayload.Control(List.of(ArenaPayload.KEY_CODE + ArenaKeys.SPACE),
                        NewYearI18n.FROST_HYDRA_CONTROL_JUMP),
                new ArenaPayload.Control(List.of(ArenaPayload.KEY_CODE + ArenaKeys.SHIFT),
                        NewYearI18n.FROST_HYDRA_CONTROL_REVIVE));
        return new ArenaPayload.Guide(NewYearI18n.FROST_HYDRA_GUIDE_TITLE, NewYearI18n.FROST_HYDRA_GUIDE_GOAL,
                rules, controls);
    }

    @Override
    public void prepare(List<Player> players) {
        double spread = config.get().getSpawnSpread();
        for (Player player : players) {
            arrived.add(new Fighter(player.getUniqueId()));
            player.teleport(map.spawnAround(spread));
        }
    }

    @Override
    public void start() {
        fight = new FrostHydraFight(config.get(), map, messenger, messageService, arrived, this::onDecided);
        fight.start();
        log.info("Frost hydra started. players={}", arrived.size());
    }

    void tick() {
        if (fight == null) {
            return;
        }
        fight.tick();
        if (fight.isOver()) {
            finish();
        }
    }

    /**
     * The hydra is dead or got away: what everybody earned.
     */
    private void onDecided(boolean won) {
        victory = won;
        FrostHydraConfig current = config.get();
        List<Fighter> ranking = fight.ranking();

        Map<UUID, ArenaOutcome> outcomes = new HashMap<>();
        for (int index = 0; index < ranking.size(); index++) {
            Fighter fighter = ranking.get(index);
            if (fighter.player() == null) {
                continue;
            }
            boolean participation = fighter.getScore() >= current.getScore().getMinimum();
            int place = won && fighter.getScore() > 0 ? index + 1 : 0;
            if (participation || place > 0) {
                outcomes.put(fighter.getId(), new ArenaOutcome(place, participation));
            }
        }
        arena.report(outcomes, List.of());
        log.info("Frost hydra decided. victory={}, players={}", won, ranking.size());
    }

    private void sendResults() {
        FrostHydraConfig current = config.get();
        List<UUID> ranking = ranking();
        String title = victory ? current.getMessages().getVictory() : current.getMessages().getDefeat();
        String summary = ranking.isEmpty() ? ""
                : SimulatorI18n.of(NewYearI18n.FROST_HYDRA_RESULTS_BEST, messenger.displayName(ranking.getFirst()));
        for (Player player : arena.getPlayers()) {
            UUID id = player.getUniqueId();
            arena.sendResults(player, new ArenaPayload.Results(title, summary, ranking.indexOf(id) + 1, victory,
                    NewYearI18n.FROST_HYDRA_VALUE_TITLE, podium(ranking, id), current.getEndDuration().toMillis()));
        }
    }

    private List<UUID> ranking() {
        return fight.ranking().stream().map(Fighter::getId).toList();
    }

    private List<ArenaPayload.Row> standings(List<UUID> ranking, UUID viewer) {
        return ArenaStandings.rows(ranking, viewer, STANDING_ROWS, messenger, this::value, this::out);
    }

    private List<ArenaPayload.Row> podium(List<UUID> ranking, UUID viewer) {
        return ArenaStandings.podium(ranking, viewer, messenger, this::value, this::out);
    }

    /**
     * The score of a fighter, the value of their row.
     */
    private String value(UUID id) {
        return Integer.toString(fight.fighter(id).getScore());
    }

    private boolean out(UUID id) {
        return fight.fighter(id).isFrozen();
    }

    @Override
    public ArenaPayload.Hud getHud(Player player) {
        if (fight == null) {
            return null;
        }
        UUID id = player.getUniqueId();
        Fighter own = fight.fighter(id);
        long frozen = fight.fighters().stream().filter(Fighter::isFrozen).count();
        List<String> stats = frozen == 0 ? List.of()
                : List.of(SimulatorI18n.of(NewYearI18n.FROST_HYDRA_STAT_FROZEN, frozen, fight.fighters().size()));
        String headline = own == null ? ""
                : SimulatorI18n.of(NewYearI18n.FROST_HYDRA_HEADLINE, own.getScore());
        return new ArenaPayload.Hud(fight.timeLeftMillis(), headline, standings(ranking(), id), stats,
                own == null ? NewYearI18n.ARENA_NOTE_SPECTATOR : "");
    }

    private void finish() {
        sendResults();
        shutdown();
        arena.end(config.get().getEndDuration());
    }

    void shutdown() {
        if (fight != null) {
            FrostHydraFight over = fight;
            fight = null;
            over.dispose();
        }
    }

    @Override
    public void leave(Player player) {
        if (fight == null) {
            arrived.removeIf(fighter -> fighter.getId().equals(player.getUniqueId()));
        } else if (fight.isViewer(player)) {
            fight.leave(player.getUniqueId());
        }
    }

    @Override
    public void onLateClient(Player player) {
        if (fight != null) {
            fight.resend(player);
        }
    }

    boolean isParticipant(Player player) {
        return fight != null && fight.isViewer(player);
    }

    boolean canThrow(Player player) {
        return fight != null && fight.canThrow(player);
    }

    boolean isFrozen(Player player) {
        return fight != null && fight.isFrozen(player);
    }

    void onThrow(Snowball snowball, Player shooter) {
        fight.onThrow(snowball, shooter);
        shooter.setCooldown(Material.SNOW_BALL, fight.cooldownTicks(shooter));
        // The thrown snowball is gone from the stack, put it back right after the throw.
        arena.getContext().after(1, task -> {
            if (fight != null) {
                fight.refill(shooter);
            }
        });
    }

    void onLand(Snowball snowball) {
        if (fight != null) {
            fight.onLand(snowball);
        }
    }

}

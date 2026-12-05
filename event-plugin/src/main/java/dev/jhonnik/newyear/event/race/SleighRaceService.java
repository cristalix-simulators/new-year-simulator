package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaKeys;
import dev.jhonnik.newyear.event.arena.ArenaMessenger;
import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.arena.ArenaStandings;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.race.RacePayload.PlayerState;
import dev.jhonnik.newyear.event.race.config.DeliverySleighConfig;
import dev.jhonnik.newyear.event.race.config.RaceConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.settings.PlayerVisibilityService;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.CursorMessage;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Sleigh race. The players wait on the start platform, the platform disappears at the start and everybody
 * flies through the same rings. The first one to get enough points wins.
 *
 * <p>The sleigh of a player is flown by their client with the keys, with the camera of the gift delivery, so it is
 * smooth. The client reports where the sleigh is; the server drops what cannot be real, keeps the real player with the
 * sleigh (so the chunks and the camera are always in one place), decides which rings were passed and tells everybody
 * where the sleighs are. Rings and sleighs are drawn by the clients, nothing of it is an entity, and the real players are
 * hidden from each other. All of it runs on the main thread.
 */
@Slf4j
public class SleighRaceService implements ArenaGame {

    private static final int STANDING_ROWS = 5;
    private static final Duration MISSED_BANNER = Duration.ofSeconds(1);
    /**
     * How often the end of the race is checked.
     */
    static final long TICK_PERIOD_TICKS = 2;
    static final long STATE_PERIOD_TICKS = 10;
    static final long POSITIONS_PERIOD_TICKS = 4;
    private static final double START_PADDING = 3;
    private static final long BOOST_SLACK_MILLIS = 400;
    /**
     * The real player is carried to the sleigh only when it is this far from them, nobody sees them anyway, the server
     * only needs them near the sleigh so the chunks are there.
     */
    private static final double CARRY_DISTANCE_SQUARED = 8 * 8;
    private static final double PASS_TOLERANCE = 1.15;
    private static final int BURST_POINTS = 24;
    private static final double SPECTATOR_HEIGHT = 12;
    /**
     * The first report may come long after the start, so the jump it makes is judged by this time at most.
     */
    private static final double MAX_REPORT_SECONDS = 2.0;
    private static final double MIN_REPORT_SECONDS = 0.05;
    private static final double SLACK_BLOCKS = 4;
    /**
     * Rings are crossed by the middle of the body, the feet are reported.
     */
    private static final double BODY_CENTER = 0.9;

    private enum State {
        WAITING, PREPARED, RUNNING, ENDING
    }

    private final NewYearArena<?> arena;
    private final ArenaMessenger messenger;
    private final MessageService messageService;
    private final ConfigSupplier<RaceConfig> config;
    private final ConfigSupplier<DeliverySleighConfig> delivery;
    private final PlayerVisibilityService visibilityService;
    private final RaceRound round = new RaceRound();
    private final SleighRaceMap map;

    private State state = State.WAITING;
    private List<RaceRing> rings = List.of();
    /**
     * The ring where the loop begins. The rings before it are the way from the start and are flown once.
     */
    private int loopStart;
    /**
     * The racers in the order the clients count them by, and the last positions that were sent.
     */
    private List<UUID> order = List.of();
    private float[] lastPositions = new float[0];
    private final Map<UUID, double[]> carried = new HashMap<>();
    /**
     * The area the sleighs fly in: the zone of the arena and the places they start from. A sleigh that starts outside of
     * the zone would be taken for lost: the client steers it back by itself and the server moves it into the zone.
     */
    private double[] flightArea = new double[6];
    private long gameEnd;

    public SleighRaceService(NewYearArena<?> arena,
                             SleighRaceMap map,
                             ConfigSupplier<RaceConfig> config,
                             ConfigSupplier<DeliverySleighConfig> delivery,
                             PlayerVisibilityService visibilityService) {
        this.arena = arena;
        this.messenger = arena.getMessenger();
        this.messageService = arena.getMessageService();
        this.map = map;
        this.config = config;
        this.delivery = delivery;
        this.visibilityService = visibilityService;
    }

    @Override
    public Location getSpawnLocation() {
        return map.getSpawn().clone();
    }

    @Override
    public Location getSpectatorLocation() {
        return map.getSpawn().clone().add(0, SPECTATOR_HEIGHT, 0);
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
    public ArenaPayload.Guide getGuide() {
        RaceConfig current = config.get();
        List<String> rules = new ArrayList<>();
        rules.add(NewYearI18n.RACE_GUIDE_ORDER);
        if (current.getGoldStreak() > 0) {
            rules.add(SimulatorI18n.of(NewYearI18n.RACE_GUIDE_GOLD, current.getGoldStreak(), current.getGoldPoints()));
        }
        List<ArenaPayload.Control> controls = List.of(
                control(NewYearI18n.RACE_CONTROL_TURN, ArenaKeys.A, ArenaKeys.D),
                control(NewYearI18n.RACE_CONTROL_HEIGHT, ArenaKeys.SPACE, ArenaKeys.SHIFT),
                new ArenaPayload.Control(List.of(ArenaPayload.KEY_BIND + NewYearI18n.KEYBIND_RACE_BOOST),
                        NewYearI18n.RACE_CONTROL_BOOST),
                new ArenaPayload.Control(List.of(ArenaPayload.KEY_BIND + SimulatorI18n.MENU_KEYBIND_HIDE_PLAYERS),
                        NewYearI18n.RACE_CONTROL_PLAYERS));
        return new ArenaPayload.Guide(NewYearI18n.RACE_GUIDE_TITLE,
                SimulatorI18n.of(NewYearI18n.RACE_GUIDE_GOAL, current.getTargetScore()),
                rules, controls);
    }

    private static ArenaPayload.Control control(String text, int... keys) {
        return new ArenaPayload.Control(Arrays.stream(keys).mapToObj(key -> ArenaPayload.KEY_CODE + key).toList(), text);
    }

    // ---------------------------------------------------------------- queries for the listener

    boolean isParticipant(Player player) {
        return round.isParticipant(player.getUniqueId());
    }

    // ---------------------------------------------------------------- the race

    /**
     * Often enough that the race ends on time.
     */
    void tick() {
        if (state == State.RUNNING && System.currentTimeMillis() >= gameEnd) {
            finish();
        }
    }

    @Override
    public void prepare(List<Player> players) {
        RaceConfig current = config.get();
        RaceTrack.Track track = RaceTrack.generate(current, map.getBounds(), map.getSpawn(), new Random());
        rings = track.rings();
        loopStart = track.loopStart();
        double[] first = rings.getFirst().getPos();
        float yaw = (float) Math.toDegrees(Math.atan2(-(first[0] - map.getSpawn().getX()),
                first[2] - map.getSpawn().getZ()));

        int index = 0;
        for (Player player : players) {
            UUID id = player.getUniqueId();
            round.join(id);
            RaceRound.Racer racer = round.get(id);

            Location spawn = map.spawnAt(index++, current.getSpawnColumns(), current.getSpawnSpacing(), yaw);
            player.teleport(spawn);
            racer.setPos(new double[]{spawn.getX(), spawn.getY(), spawn.getZ()});
            racer.setYaw(yaw);
            carried.put(id, racer.getPos().clone());
        }

        flightArea = map.getBounds().clone();
        for (UUID id : round.getParticipants()) {
            double[] at = round.get(id).getPos();
            flightArea[0] = Math.min(flightArea[0], at[0] - START_PADDING);
            flightArea[1] = Math.max(flightArea[1], at[0] + START_PADDING);
            flightArea[2] = Math.min(flightArea[2], at[1] - START_PADDING);
            flightArea[3] = Math.max(flightArea[3], at[1] + START_PADDING);
            flightArea[4] = Math.min(flightArea[4], at[2] - START_PADDING);
            flightArea[5] = Math.max(flightArea[5], at[2] + START_PADDING);
        }
        order = new ArrayList<>(round.getParticipants());
        hideRacers(players);

        state = State.PREPARED;
        for (Player player : players) {
            sendStart(player, round.get(player.getUniqueId()));
        }
        broadcastState();
        log.info("Sleigh race prepared. players={}, rings={}", players.size(), rings.size());
    }

    /**
     * Everything the client needs to show the race and to fly the sleigh of its player.
     */
    private void sendStart(Player player, RaceRound.Racer racer) {
        RaceConfig current = config.get();
        List<PlayerState> racers = new ArrayList<>();
        for (UUID id : order) {
            racers.add(new PlayerState(id.toString(), messenger.displayName(id)));
        }
        boolean hidePlayers = arena.getEventMetadata().getHidingPlayers().contains(player.getUniqueId());
        messageService.send(player, RacePayload.START, startPayload(current, player.getUniqueId(),
                racer.getPos(), racer.getYaw(), ringPayloads(current), racers, hidePlayers));
        lastPositions = new float[0];
    }

    @Override
    public void onLateClient(Player player) {
        RaceRound.Racer racer = round.get(player.getUniqueId());
        if (racer != null && (state == State.PREPARED || state == State.RUNNING)) {
            sendStart(player, racer);
            broadcastState();
        }
    }

    /**
     * The rings the way the clients draw them: the model stands upright and looks along the flight through the ring.
     * Its origin is at the bottom, so it is lowered by the height of the middle of the ring to put the middle where the
     * server counts the passes.
     */
    private List<RacePayload.Ring> ringPayloads(RaceConfig current) {
        ModelDisplay model = current.getRingModel();
        double lift = model == null ? 0 : current.getRingCenterPixels() * model.getScale() / 16;
        List<RacePayload.Ring> payloads = new ArrayList<>();
        for (RaceRing ring : rings) {
            double[] pos = ring.getPos();
            double[] normal = ring.getNormal();
            double yaw = Math.toDegrees(Math.atan2(-normal[0], normal[2])) + current.getRingYawOffset();
            payloads.add(new RacePayload.Ring(new double[]{pos[0], pos[1] - lift, pos[2]}, yaw, pos.clone(),
                    normal.clone()));
        }
        return payloads;
    }

    private RacePayload.Start startPayload(RaceConfig current, UUID id, double[] spawn, float yaw,
                                           List<RacePayload.Ring> ringPayloads, List<PlayerState> racers,
                                           boolean hidePlayers) {
        DeliverySleighConfig.Sleigh sleigh = delivery.get().getSleigh();
        double[] area = flightArea;
        RacePayload.Flight flight = new RacePayload.Flight(
                current.getCruiseSpeed(), current.getBoostSpeed(), current.getBoostSeconds(), current.getTurnRate(),
                current.getBoostTurnFactor(), current.getMaxPitch(),
                current.getBoostCooldownSeconds(), area[0], area[1], area[2], area[3], area[4], area[5]);
        return new RacePayload.Start(id.toString(), current.getCameraHeight(), current.getCameraDistance(), current.getCameraFocus(), sleigh.getModel(),
                sleigh.getModelYaw(), sleigh.getRiderOffset(), spawn.clone(), yaw, flight, hidePlayers,
                current.getRingModel(), current.getNextRingModel(), current.getGoldRingModel(), ringPayloads,
                racers);
    }

    @Override
    public void start() {
        if (state != State.PREPARED) {
            return;
        }
        long now = System.currentTimeMillis();
        RaceConfig current = config.get();
        state = State.RUNNING;
        gameEnd = now + current.getGameDuration().toMillis();
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            // The sleigh is flown by the client, the real player is carried to it. Without this the game would see a
            // player in the air and take them for a cheater.
            player.setAllowFlight(true);
            player.setFlying(true);
            round.get(player.getUniqueId()).setReportedAt(now);
        }
        map.removePlatform();
        if (current.isEffects()) {
            for (Player player : arena.onlinePlayers(round.getParticipants())) {
                player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_LARGE_BLAST, 1f, 1f);
            }
        }
        broadcastState();
        log.info("Sleigh race started. players={}", round.getStartPlayers());
    }

    // ---------------------------------------------------------------- reports of the clients

    /**
     * Nobody moves by themselves: before the start they stand, during the race the sleigh is flown by the client and the
     * real player is carried by the server. Only the head turns.
     */
    void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to != null && from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) > 0) {
            Location location = from.clone();
            location.setYaw(to.getYaw());
            location.setPitch(to.getPitch());
            event.setTo(location);
        }
    }

    /**
     * Takes the position of a sleigh. A jump that is faster than anything possible is shortened, so a client that lost
     * the way is followed step by step and not dropped for good, and nobody is taken out of the arena. A ring counts when
     * the move crosses it. The real player and the sleigh entity are moved to the position.
     */
    void onReport(Player player, RacePayload.Report report) {
        if (state != State.RUNNING && state != State.ENDING) {
            return;
        }
        RaceRound.Racer racer = round.get(player.getUniqueId());
        double[] reported = report.getPos();
        if (racer == null || reported == null || reported.length != 3 || !finite(reported)) {
            return;
        }

        RaceConfig current = config.get();
        long now = System.currentTimeMillis();
        double[] previous = racer.getPos();
        double[] next = reported.clone();
        if (previous != null) {
            double seconds = Math.max(MIN_REPORT_SECONDS,
                    Math.min(MAX_REPORT_SECONDS, (now - racer.getReportedAt()) / 1000.0));
            double allowed = current.getBoostSpeed() * current.getSpeedTolerance() * seconds + SLACK_BLOCKS;
            double distance = distance(previous, next);
            if (distance > allowed) {
                for (int i = 0; i < 3; i++) {
                    next[i] = previous[i] + (next[i] - previous[i]) * allowed / distance;
                }
            }
        }
        double[] area = flightArea;
        next[0] = Math.max(area[0], Math.min(area[1], next[0]));
        next[1] = Math.max(area[2], Math.min(area[3], next[1]));
        next[2] = Math.max(area[4], Math.min(area[5], next[2]));

        if (state == State.RUNNING && previous != null) {
            checkRings(player, racer, previous, next, now, current);
        }

        boolean boosting = report.isBoosting() && (racer.isBoosting() || useBoost(player, racer, now, current));
        if (boosting && current.isEffects()) {
            trail(next);
        }
        racer.setPos(next);
        racer.setYaw(report.getYaw());
        racer.setPitch((float) clean(report.getPitch(), current.getMaxPitch()));
        racer.setSpeed(clean(report.getSpeed(), current.getBoostSpeed() * current.getSpeedTolerance()));
        racer.setBoosting(boosting);
        racer.setReportedAt(now);

        Location at = new Location(player.getWorld(), next[0], next[1], next[2], report.getYaw(), 0);
        double[] last = carried.get(player.getUniqueId());
        if (last == null || distanceSquared(last, next) > CARRY_DISTANCE_SQUARED) {
            player.teleport(at);
            carried.put(player.getUniqueId(), next.clone());
        }
    }

    /**
     * A new boost needs the cooldown of the last one to be over. The client counts it on its own, so a little is let
     * through for the time a report takes. Without it the boost is not counted, and the speed limit shortens the jump.
     */
    private boolean useBoost(Player player, RaceRound.Racer racer, long now, RaceConfig current) {
        if (now + BOOST_SLACK_MILLIS < racer.getBoostReadyAt()) {
            return false;
        }

        racer.setBoostReadyAt(now + (long) (current.getBoostCooldownSeconds() * 1000));
        if (current.isEffects()) {
            player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_LAUNCH, 1f, 1f);
        }
        return true;
    }

    private void checkRings(Player player, RaceRound.Racer racer, double[] from, double[] to, long now,
                            RaceConfig current) {
        double[] start = {from[0], from[1] + BODY_CENTER, from[2]};
        double[] end = {to[0], to[1] + BODY_CENTER, to[2]};
        for (int index = 0; index < rings.size(); index++) {
            RaceRing ring = rings.get(index);
            double[] center = ring.getPos();
            double[] normal = ring.getNormal();
            double before = dot(start, center, normal);
            double after = dot(end, center, normal);
            if (before >= 0 || after < 0) {
                continue;
            }

            double t = before / (before - after);
            double[] crossing = {start[0] + (end[0] - start[0]) * t, start[1] + (end[1] - start[1]) * t,
                    start[2] + (end[2] - start[2]) * t};
            double offset = distance(crossing, center);
            if (offset > ring.getRadius() * PASS_TOLERANCE) {
                continue;
            }

            Long last = racer.getLastPass().get(index);
            if (last != null && now - last < current.getPassCooldown().toMillis()) {
                continue;
            }

            racer.getLastPass().put(index, now);
            pass(player, racer, index, ring, Math.max(0, Math.min(1, 1 - offset / ring.getRadius())), now, current);
            if (state != State.RUNNING) {
                return;
            }
        }
    }

    private void pass(Player player, RaceRound.Racer racer, int index, RaceRing ring, double quality, long now,
                      RaceConfig current) {
        // Only the ring that is next gives points and boost. Any other ring that is flown through is no more than a
        // way to go on from: the race continues with the ring after it.
        boolean inOrder = index == racer.getNextRing();
        boolean gold = inOrder && racer.isGoldNext();
        int points = inOrder ? (gold ? current.getGoldPoints() : current.getRingPoints()) : 0;
        if (inOrder) {
            racer.setScore(racer.getScore() + points);
            racer.setScoredAt(now);
            racer.setStreak(racer.getStreak() + 1);
        } else {
            racer.setStreak(0);
        }
        racer.setGoldNext(inOrder && current.getGoldStreak() > 0 && racer.getStreak() % current.getGoldStreak() == 0);
        racer.setNextRing(index + 1 >= rings.size() ? loopStart : index + 1);
        if (inOrder) {
            Wada.get().getAlertManager().sendCursorMessage(CursorMessage.builder()
                    .messages((gold ? "§6+" : "§b+") + points)
                    .build(), player);
        } else {
            arena.banner(List.of(player), SimulatorI18n.of(NewYearI18n.RACE_HUD_PASSED_OTHER,
                    racer.getNextRing() + 1), ArenaPayload.STYLE_INFO, MISSED_BANNER);
        }
        if (inOrder && current.isEffects()) {
            passEffects(player, ring, gold, quality);
        }

        if (racer.getScore() >= current.getTargetScore()) {
            finish();
        } else {
            broadcastState();
            arena.sendHud(player);
        }
    }

    // ---------------------------------------------------------------- state for the clients

    /**
     * A few times a second: the phase and the next ring go to every player of the race.
     */
    void broadcastState() {
        if (state == State.WAITING) {
            return;
        }

        String phase = switch (state) {
            case RUNNING -> RacePayload.PHASE_RUNNING;
            case ENDING -> RacePayload.PHASE_ENDING;
            default -> RacePayload.PHASE_PREPARED;
        };
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            RaceRound.Racer racer = round.get(player.getUniqueId());
            messageService.send(player, RacePayload.STATE,
                    new RacePayload.State(phase, racer.getNextRing() + 1, racer.isGoldNext()));
        }
    }

    @Override
    public ArenaPayload.Hud getHud(Player player) {
        if (state != State.RUNNING) {
            return null;
        }
        UUID id = player.getUniqueId();
        RaceRound.Racer racer = round.get(id);
        List<String> stats = new ArrayList<>();
        if (racer != null) {
            stats.add(SimulatorI18n.of(NewYearI18n.RACE_STAT_RING, racer.getNextRing() + 1, rings.size()));
        }
        String headline = racer == null ? ""
                : SimulatorI18n.of(NewYearI18n.RACE_HEADLINE, racer.getScore(), config.get().getTargetScore());
        return new ArenaPayload.Hud(Math.max(0, gameEnd - System.currentTimeMillis()), headline,
                standings(round.ranking(), id), stats, racer == null ? NewYearI18n.ARENA_NOTE_SPECTATOR : "");
    }

    private List<ArenaPayload.Row> standings(List<UUID> ranking, UUID viewer) {
        return ArenaStandings.rows(ranking, viewer, STANDING_ROWS, messenger,
                id -> Integer.toString(round.score(id)), id -> false);
    }

    /**
     * Where everybody is, one message for all. Nothing is sent when nobody moved.
     */
    void broadcastPositions() {
        if (state == State.WAITING) {
            return;
        }

        float[] data = new float[order.size() * RacePayload.POSITION_STRIDE];
        int length = 0;
        for (int index = 0; index < order.size(); index++) {
            RaceRound.Racer racer = round.get(order.get(index));
            if (racer == null || racer.getPos() == null) {
                continue;
            }
            data[length++] = index;
            data[length++] = tenth(racer.getPos()[0]);
            data[length++] = tenth(racer.getPos()[1]);
            data[length++] = tenth(racer.getPos()[2]);
            data[length++] = tenth(racer.getYaw());
            data[length++] = tenth(racer.getPitch());
            data[length++] = tenth(racer.getSpeed());
        }
        data = Arrays.copyOf(data, length);
        if (Arrays.equals(data, lastPositions)) {
            return;
        }

        lastPositions = data;
        RacePayload.Positions payload = new RacePayload.Positions(data);
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            messageService.send(player, RacePayload.POSITIONS, payload);
        }
    }

    /**
     * A reported number that is not a number, or is out of range, is taken as it is clipped.
     */
    private static double clean(double value, double limit) {
        return Double.isFinite(value) ? Math.max(-limit, Math.min(limit, value)) : 0;
    }

    private static float tenth(double value) {
        return Math.round(value * 10) / 10f;
    }

    // ---------------------------------------------------------------- effects

    /**
     * Sparks behind a sleigh that is boosting, seen by everybody in the race.
     */
    private void trail(double[] at) {
        Location where = new Location(map.getSpawn().getWorld(), at[0], at[1] + BODY_CENTER, at[2]);
        Wada.get().getParticleManager().spawn(WadaParticle.SPARKS, where, 3, 0.4, 0.4, 0.4,
                arena.onlinePlayers(round.getParticipants()).toArray(new Player[0]));
    }

    /**
     * A ring of sparks at the ring that was passed, for everybody in the race, and a sound for the one who passed it.
     * The closer to the middle, the higher the sound.
     */
    private void passEffects(Player passer, RaceRing ring, boolean gold, double quality) {
        double[] center = ring.getPos();
        Location where = new Location(map.getSpawn().getWorld(), center[0], center[1], center[2]);
        Wada.get().getParticleManager().spawn(gold ? WadaParticle.GOLDDUST : WadaParticle.FIREWORK, where,
                BURST_POINTS, SpawnZone.sphere(ring.getRadius() * 0.8),
                arena.onlinePlayers(round.getParticipants()).toArray(new Player[0]));

        Sound sound = gold ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        passer.playSound(passer.getLocation(), sound, 1f, (float) (0.8 + 0.8 * quality));
    }

    // ---------------------------------------------------------------- the end

    private void finish() {
        if (state != State.RUNNING) {
            return;
        }

        RaceConfig current = config.get();
        List<UUID> ranking = round.ranking();

        state = State.ENDING;
        broadcastState();
        sendResults(current, ranking);

        Map<UUID, ArenaOutcome> outcomes = new HashMap<>();
        for (int place = 1; place <= ranking.size(); place++) {
            outcomes.put(ranking.get(place - 1), new ArenaOutcome(place, false));
        }
        arena.report(outcomes, ranking.isEmpty() ? List.of() : List.of(messenger.displayName(ranking.getFirst())));
        arena.end(current.getEndDuration());
        log.info("Sleigh race finished. players={}", round.getStartPlayers());
    }

    private void sendResults(RaceConfig current, List<UUID> ranking) {
        String summary = ranking.isEmpty() ? ""
                : SimulatorI18n.of(NewYearI18n.ARENA_RESULTS_WINNER, messenger.displayName(ranking.getFirst()));
        for (Player player : arena.getPlayers()) {
            UUID id = player.getUniqueId();
            int place = ranking.indexOf(id) + 1;
            arena.sendResults(player, new ArenaPayload.Results(NewYearI18n.RACE_GUIDE_TITLE, summary, place,
                    place == 1, NewYearI18n.RACE_VALUE_TITLE, standings(ranking, id),
                    current.getEndDuration().toMillis()));
        }
    }

    // ---------------------------------------------------------------- players

    /**
     * A leaving racer is out.
     */
    @Override
    public void leave(Player player) {
        UUID id = player.getUniqueId();
        visibilityService.handleQuit(player);
        RaceRound.Racer racer = round.get(id);
        if (racer == null) {
            return;
        }

        round.leave(id);
        carried.remove(id);
        if (round.isEmpty()) {
            // Everybody left, nothing to wait for.
            state = State.ENDING;
            arena.end(Duration.ZERO);
        }
    }

    /**
     * The real players of the racers are never seen by each other: the sleighs are drawn by the clients, and the
     * setting of the player that hides players decides whether those are shown.
     */
    private void hideRacers(List<Player> racers) {
        for (Player viewer : racers) {
            for (Player target : racers) {
                if (viewer != target) {
                    visibilityService.hide(viewer, target);
                }
            }
        }
    }

    // ---------------------------------------------------------------- math

    private static boolean finite(double[] values) {
        for (double value : values) {
            if (!Double.isFinite(value)) {
                return false;
            }
        }
        return true;
    }

    private static double distance(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double distanceSquared(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return dx * dx + dy * dy + dz * dz;
    }

    private static double dot(double[] point, double[] center, double[] normal) {
        return (point[0] - center[0]) * normal[0] + (point[1] - center[1]) * normal[1] + (point[2] - center[2]) * normal[2];
    }

}

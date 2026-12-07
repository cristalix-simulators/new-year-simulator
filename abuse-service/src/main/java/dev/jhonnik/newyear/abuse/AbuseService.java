package dev.jhonnik.newyear.abuse;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import java.util.HashMap;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Authoritative cross-realm abuse state: one running abuse, a shared cooldown after it ends,
 * and a roulette roll in progress.
 * State is persisted so a service restart keeps it.
 */
@Slf4j
public class AbuseService {

    private static final String STATE_ID = "state";

    private final ISocketClient socketClient;
    private final ScheduledExecutorService scheduler;
    private final ConfigSupplier<AbuseConfig> config;
    private final MongoCollection<AbuseStateData> collection;

    private String runningAbuseId;
    private long startTime;
    private long endTime;
    private UUID initiator;
    private long cooldownUntil;
    private String pendingAbuseId;
    private UUID pendingPlayer;
    private long rollEnd;
    private boolean arenaSeen;
    private final Map<String, Integer> activeArenas = new HashMap<>();

    private ScheduledFuture<?> tick;
    /**
     * The last write of the state. Every write waits for the previous one, so an older state can never land after a
     * newer one.
     */
    private CompletableFuture<?> lastSave = CompletableFuture.completedFuture(null);

    public AbuseService(ISocketClient socketClient,
                        ScheduledExecutorService scheduler,
                        MongoDatabase database,
                        ConfigSupplier<AbuseConfig> config) {
        this.socketClient = socketClient;
        this.scheduler = scheduler;
        this.config = config;
        this.collection = database.getCollection("abuse_state_" + BaseServiceApp.PROFILE, AbuseStateData.class);
    }

    public void init() {
        load();

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(AbuseRequestPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(false)
                        .build(),
                Capability.builder()
                        .className(AbuseSnapshotRequestPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(false)
                        .build(),
                Capability.builder()
                        .className(AbuseArenaPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(false)
                        .build()
        );

        socketClient.addListener(AbuseArenaPayload.class, (_, payload) -> onArena(payload));

        socketClient.addListener(AbuseRequestPayload.class, (realmId, payload) -> {
            payload.setResponse(handle(payload));
            socketClient.forward(realmId, payload);
        });

        socketClient.addListener(AbuseSnapshotRequestPayload.class, (realmId, payload) -> {
            payload.setSnapshot(snapshot());
            socketClient.forward(realmId, payload);
        });

        this.tick = scheduler.scheduleAtFixedRate(() -> {
            try {
                run();
            } catch (RuntimeException e) {
                log.error("Failed to update abuse state.", e);
            }
        }, 1, 1, TimeUnit.SECONDS);

        // Realms that are already running learn the restored state right away.
        broadcast();
    }

    public void destroy() {
        if (tick != null) {
            tick.cancel(false);
        }
    }

    private synchronized void onArena(AbuseArenaPayload payload) {
        int count = activeArenas.merge(payload.getEventId(), payload.isStarted() ? 1 : -1,
                (current, delta) -> Math.max(0, current + delta));
        save();
        log.info("Event arena state changed. eventId={}, started={}, activeArenas={}",
                payload.getEventId(), payload.isStarted(), count);
    }

    private synchronized AbuseResponse handle(AbuseRequestPayload request) {
        AbuseConfig current = config.get();
        if (!current.isEnabled() || request.getAction() == null) {
            return AbuseResponse.DISABLED;
        }

        long now = System.currentTimeMillis();
        return switch (request.getAction()) {
            case START -> handleStart(current, request, now);
            case STOP -> handleStop(now);
            case ACTIVATE, ROLL -> handleRoll(current, request, now);
        };
    }

    private AbuseResponse handleStart(AbuseConfig current, AbuseRequestPayload request, long now) {
        AbuseProperties abuse = request.getAbuseId() == null ? null : current.find(request.getAbuseId()).orElse(null);
        if (abuse == null) {
            return AbuseResponse.UNKNOWN;
        }

        if (runningAbuseId != null || pendingAbuseId != null) {
            if (!request.isForce()) {
                return AbuseResponse.BUSY;
            }
            pendingAbuseId = null;
            pendingPlayer = null;
            if (runningAbuseId != null) {
                endRunning(now, false);
            }
        } else if (now < cooldownUntil && !request.isForce()) {
            return AbuseResponse.COOLDOWN;
        }

        startAbuse(abuse, request.getPlayerId(), now);
        return AbuseResponse.STARTED;
    }

    private AbuseResponse handleStop(long now) {
        if (runningAbuseId == null) {
            return AbuseResponse.NOT_RUNNING;
        }
        endRunning(now, true);
        return AbuseResponse.STOPPED;
    }

    /**
     * Starts a random abuse with the roulette animation. Refused while an abuse runs or
     * during the cooldown, {@code force} ignores both and replaces what is running.
     */
    private AbuseResponse handleRoll(AbuseConfig current, AbuseRequestPayload request, long now) {
        List<AbuseProperties> pool = current.getAbuses();
        if (pool.isEmpty()) {
            return AbuseResponse.UNKNOWN;
        }

        if (runningAbuseId != null || pendingAbuseId != null) {
            if (!request.isForce()) {
                request.setBlockedUntil(getBlockingPhaseEnd(current));
                return AbuseResponse.BUSY;
            }
            pendingAbuseId = null;
            pendingPlayer = null;
            if (runningAbuseId != null) {
                endRunning(now, false);
            }
        } else if (now < cooldownUntil && !request.isForce()) {
            request.setBlockedUntil(cooldownUntil);
            return AbuseResponse.COOLDOWN;
        }

        beginRoll(pool, request.getPlayerId(), now);
        return AbuseResponse.STARTED;
    }

    private long getBlockingPhaseEnd(AbuseConfig current) {
        if (pendingAbuseId != null) {
            return rollEnd;
        }
        AbuseProperties running = current.find(runningAbuseId).orElse(null);
        if (running != null && running.getType() == AbuseType.ARENA) {
            return endTime + current.getArenaMaxDuration().toMillis();
        }
        return endTime;
    }

    private synchronized void run() {
        long now = System.currentTimeMillis();
        if (runningAbuseId != null && isFinished(now)) {
            endRunning(now, true);
        }

        if (pendingAbuseId != null && now >= rollEnd) {
            finishRoll(now);
        }
    }

    /**
     * Picks the abuse right away, tells every realm to play the roulette animation and starts the
     * abuse once it is over.
     */
    private void beginRoll(List<AbuseProperties> pool, UUID player, long now) {
        AbuseProperties winner = pickRandom(pool);
        long rollMillis = config.get().getRollDuration().toMillis();
        if (rollMillis <= 0) {
            startAbuse(winner, player, now);
            return;
        }

        this.pendingAbuseId = winner.getId();
        this.pendingPlayer = player;
        this.rollEnd = now + rollMillis;
        save();
        socketClient.write(BaseServiceApp.NAMESPACE, new AbuseRollPayload(
                pool.stream().map(AbuseProperties::getId).toList(), winner.getId(), player, rollMillis));
        log.info("Abuse roulette rolled. winnerId={}, playerId={}, rollMs={}", winner.getId(), player, rollMillis);
    }

    private void finishRoll(long now) {
        AbuseProperties winner = config.get().find(pendingAbuseId).orElse(null);
        UUID player = pendingPlayer;
        String winnerId = pendingAbuseId;
        this.pendingAbuseId = null;
        this.pendingPlayer = null;

        if (winner == null) {
            log.error("Rolled abuse is not configured anymore. abuseId={}, playerId={}", winnerId, player);
            save();
            return;
        }
        startAbuse(winner, player, now);
    }

    private void startAbuse(AbuseProperties abuse, UUID player, long now) {
        long durationMillis = abuse.getType() == AbuseType.ARENA
                ? abuse.getRegistration().toMillis()
                : abuse.getDuration().toMillis();

        this.runningAbuseId = abuse.getId();
        this.arenaSeen = false;
        if (abuse.getType() == AbuseType.ARENA) {
            // An arena that never reported its end must not hold this run.
            activeArenas.remove(abuse.getEventId());
        }
        this.startTime = now;
        this.endTime = now + durationMillis;
        this.initiator = player;
        save();
        broadcast();
        log.info("Abuse started. abuseId={}, initiator={}, durationMs={}", abuse.getId(), player, durationMillis);
    }

    /**
     * A global abuse ends with its timer. An arena abuse ends once the registration is closed and every
     * arena of its event has finished, so the cooldown starts after the event itself.
     */
    private boolean isFinished(long now) {
        AbuseConfig current = config.get();
        AbuseProperties running = current.find(runningAbuseId).orElse(null);
        if (running == null || running.getType() != AbuseType.ARENA) {
            return now >= endTime;
        }

        if (activeArenas.getOrDefault(running.getEventId(), 0) > 0) {
            if (!arenaSeen) {
                arenaSeen = true;
                save();
            }
            return now >= endTime + current.getArenaMaxDuration().toMillis();
        }

        if (now < endTime) {
            return false;
        }
        if (arenaSeen) {
            return true;
        }
        return now >= endTime + current.getArenaStartGrace().toMillis();
    }

    private void endRunning(long now, boolean applyCooldown) {
        String endedId = runningAbuseId;
        this.runningAbuseId = null;
        this.initiator = null;
        if (applyCooldown) {
            this.cooldownUntil = now + config.get().getCooldown().toMillis();
        }
        save();
        broadcast();
        log.info("Abuse ended. abuseId={}, cooldownUntil={}", endedId, cooldownUntil);
    }

    private AbuseProperties pickRandom(List<AbuseProperties> abuses) {
        int total = abuses.stream().mapToInt(abuse -> Math.max(0, abuse.getWeight())).sum();
        if (total <= 0) {
            return abuses.get(ThreadLocalRandom.current().nextInt(abuses.size()));
        }

        int roll = ThreadLocalRandom.current().nextInt(total);
        for (AbuseProperties abuse : abuses) {
            roll -= Math.max(0, abuse.getWeight());
            if (roll < 0) {
                return abuse;
            }
        }
        return abuses.getLast();
    }

    private synchronized AbuseSnapshot snapshot() {
        return new AbuseSnapshot(runningAbuseId, startTime, endTime, initiator, cooldownUntil);
    }

    private void broadcast() {
        socketClient.write(BaseServiceApp.NAMESPACE, new AbuseStatePayload(snapshot()));
    }

    private void load() {
        AbuseStateData data = Mono.from(collection.find(Filters.eq("_id", STATE_ID)).first())
                .block(Duration.ofSeconds(15));
        if (data == null) {
            return;
        }

        this.runningAbuseId = data.getRunningAbuseId();
        this.startTime = data.getStartTime();
        this.endTime = data.getEndTime();
        this.initiator = data.getInitiator();
        this.cooldownUntil = data.getCooldownUntil();
        this.pendingAbuseId = data.getPendingAbuseId();
        this.pendingPlayer = data.getPendingPlayer();
        this.rollEnd = data.getRollEnd();
        this.arenaSeen = data.isArenaSeen();
        if (data.getActiveArenas() != null) {
            activeArenas.putAll(data.getActiveArenas());
        }
        log.info("Abuse state loaded. runningAbuseId={}, cooldownUntil={}", runningAbuseId, cooldownUntil);
    }

    private void save() {
        AbuseStateData data = new AbuseStateData();
        data.setId(STATE_ID);
        data.setRunningAbuseId(runningAbuseId);
        data.setStartTime(startTime);
        data.setEndTime(endTime);
        data.setInitiator(initiator);
        data.setCooldownUntil(cooldownUntil);
        data.setPendingAbuseId(pendingAbuseId);
        data.setPendingPlayer(pendingPlayer);
        data.setRollEnd(rollEnd);
        data.setArenaSeen(arenaSeen);
        data.setActiveArenas(new HashMap<>(activeArenas));

        lastSave = lastSave
                .handle((ignored, error) -> null)
                .thenCompose(ignored -> Mono.from(
                        collection.replaceOne(Filters.eq("_id", STATE_ID), data, new ReplaceOptions().upsert(true))
                ).toFuture())
                .whenComplete((ignored, error) -> {
                    if (error != null) {
                        log.error("Failed to save abuse state.", error);
                    }
                });
    }

}

package dev.jhonnik.newyear.abuse;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.abuse.arena.ArenaPlayersPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRealm;
import dev.jhonnik.newyear.abuse.arena.ArenaResultPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRewardsAckPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaRewardsPayload;
import dev.jhonnik.newyear.abuse.arena.ArenaSettings;
import dev.jhonnik.newyear.abuse.arena.ArenaWinnersPayload;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.cristalix.core.multiarena.ArenaInfo;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Arena games run on the arena realm: gathers the registered players of all game servers into arenas, and keeps the
 * outcomes of the finished games until the game servers claim them and confirm that the rewards were given. Roulette
 * items that have to be given back wait in the same place.
 */
@Slf4j
public class ArenaService {

    private static final long ARENA_REQUEST_TIMEOUT_SECONDS = 15;
    private static final String ID = "_id";
    private static final String PLACEMENTS = "placements";
    private static final String EVENT_ID = "eventId";
    private static final String PLACE = "place";
    private static final String PARTICIPATION = "participation";
    private static final String ROULETTE_REFUND = "rouletteRefund";
    private static final String CLAIM_ID = "claimId";
    private static final String CLAIMED_AT = "claimedAt";
    /**
     * A claim that was not confirmed for this long is given to the next claim.
     */
    private static final Duration CLAIM_TIMEOUT = Duration.ofMinutes(5);

    /**
     * The list one server sent.
     */
    private record Request(RealmId realmId, ArenaPlayersPayload payload) {
    }

    private final ISocketClient socketClient;
    private final IMultiArenaService arenaService;
    private final ScheduledExecutorService scheduler;
    private final ConfigSupplier<AbuseConfig> config;
    private final MongoCollection<Document> rewards;
    private final Map<String, List<Request>> gathering = new HashMap<>();

    public ArenaService(ISocketClient socketClient,
                        IMultiArenaService arenaService,
                        ScheduledExecutorService scheduler,
                        MongoDatabase database,
                        ConfigSupplier<AbuseConfig> config) {
        this.socketClient = socketClient;
        this.arenaService = arenaService;
        this.scheduler = scheduler;
        this.config = config;
        this.rewards = database.getCollection("arena_rewards_" + BaseServiceApp.PROFILE);
    }

    public void init() {
        socketClient.registerCapabilities(
                capability(ArenaPlayersPayload.class),
                capability(ArenaResultPayload.class),
                capability(ArenaRewardsPayload.class),
                capability(ArenaRewardsAckPayload.class),
                capability(RouletteRefundPayload.class)
        );

        socketClient.addListener(ArenaPlayersPayload.class, (realmId, payload) -> gather(realmId, payload));
        socketClient.addListener(ArenaResultPayload.class, (_, payload) -> accept(payload));
        socketClient.addListener(ArenaRewardsPayload.class, this::claim);
        socketClient.addListener(ArenaRewardsAckPayload.class, (_, payload) -> acknowledge(payload));
        socketClient.addListener(RouletteRefundPayload.class, (_, payload) -> refund(payload));
    }

    private static Capability capability(Class<?> payload) {
        return Capability.builder()
                .className(payload.getName())
                .namespace(BaseServiceApp.NAMESPACE)
                .notification(false)
                .build();
    }

    /**
     * The registration closes on every server at about the same time, the first list opens a short window for the rest.
     */
    private synchronized void gather(RealmId realmId, ArenaPlayersPayload payload) {
        gathering.computeIfAbsent(payload.getEventId(), eventId -> {
            scheduler.schedule(() -> launch(eventId), config.get().getArenaGatherDuration().toMillis(),
                    TimeUnit.MILLISECONDS);
            return new ArrayList<>();
        }).add(new Request(realmId, payload));
    }

    private void launch(String eventId) {
        List<Request> requests;
        synchronized (this) {
            requests = gathering.remove(eventId);
        }
        if (requests == null) {
            return;
        }

        Map<UUID, RealmId> players = new LinkedHashMap<>();
        Set<UUID> hiding = new HashSet<>();
        int maxPlayers = 0;
        for (Request request : requests) {
            ArenaPlayersPayload payload = request.payload();
            payload.getPlayers().forEach(playerId -> players.put(playerId, request.realmId()));
            hiding.addAll(payload.getHidingPlayers());
            if (payload.getMaxPlayers() > 0) {
                maxPlayers = maxPlayers == 0 ? payload.getMaxPlayers() : Math.min(maxPlayers, payload.getMaxPlayers());
            }
        }

        try {
            AbuseProperties abuse = config.get().findArena(eventId).orElse(null);
            if (abuse == null) {
                log.error("No arena abuse is configured for the event. eventId={}", eventId);
                refuse(eventId, players, ArenaPlayersPayload.Refusal.UNAVAILABLE);
                return;
            }
            if (players.isEmpty() || players.size() < abuse.getMinPlayers()) {
                log.info("Arena cancelled, not enough players. eventId={}, players={}", eventId, players.size());
                refuse(eventId, players, ArenaPlayersPayload.Refusal.NOT_ENOUGH_PLAYERS);
                return;
            }

            split(players, maxPlayers).forEach(group -> createArena(eventId, abuse, group, hiding));
        } catch (RuntimeException e) {
            log.error("Failed to launch arena. eventId={}", eventId, e);
            refuse(eventId, players, ArenaPlayersPayload.Refusal.UNAVAILABLE);
        }
    }

    /**
     * As few arenas as the limit allows, with about the same number of players in each.
     */
    private static List<Map<UUID, RealmId>> split(Map<UUID, RealmId> players, int maxPlayers) {
        int arenas = maxPlayers > 0 ? (players.size() + maxPlayers - 1) / maxPlayers : 1;
        List<Map<UUID, RealmId>> groups = new ArrayList<>();
        for (int i = 0; i < arenas; i++) {
            groups.add(new LinkedHashMap<>());
        }
        int index = 0;
        for (Map.Entry<UUID, RealmId> player : players.entrySet()) {
            groups.get(index++ % arenas).put(player.getKey(), player.getValue());
        }
        return groups;
    }

    private void createArena(String eventId,
                             AbuseProperties abuse,
                             Map<UUID, RealmId> players,
                             Set<UUID> hiding) {
        JsonObject backRealms = new JsonObject();
        JsonArray hidingPlayers = new JsonArray();
        players.forEach((playerId, realmId) -> {
            backRealms.addProperty(playerId.toString(), realmId.getRealmName());
            if (hiding.contains(playerId)) {
                hidingPlayers.add(playerId.toString());
            }
        });
        JsonObject settings = new JsonObject();
        settings.addProperty(ArenaSettings.EVENT_ID, UUID.randomUUID().toString());
        settings.add(ArenaSettings.BACK_REALMS, backRealms);
        settings.add(ArenaSettings.HIDING_PLAYERS, hidingPlayers);

        ArenaInfo info = ArenaInfo.builder()
                .name(ArenaRealm.arenaName(BaseServiceApp.PROFILE))
                .type(eventId)
                .minPlayers(Math.min(abuse.getMinPlayers(), players.size()))
                .maxPlayers(players.size())
                .settings(settings)
                .build();
        arenaService.createArenaRequest(info, players.keySet())
                .orTimeout(ARENA_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .whenComplete((realmId, error) -> {
                    if (error != null) {
                        log.error("Failed to create arena. eventId={}, players={}", eventId, players.size(), error);
                        refuse(eventId, players, ArenaPlayersPayload.Refusal.UNAVAILABLE);
                        return;
                    }
                    log.info("Arena created. eventId={}, realmId={}, players={}", eventId, realmId, players.size());
                });
    }

    private void refuse(String eventId, Map<UUID, RealmId> players, ArenaPlayersPayload.Refusal refusal) {
        Map<RealmId, List<UUID>> byRealm = new HashMap<>();
        players.forEach((playerId, realmId) -> byRealm.computeIfAbsent(realmId, _ -> new ArrayList<>()).add(playerId));
        byRealm.forEach((realmId, ids) ->
                socketClient.forward(realmId, new ArenaPlayersPayload(eventId, ids, refusal)));
    }

    private void accept(ArenaResultPayload payload) {
        if (!payload.getWinners().isEmpty()) {
            socketClient.write(BaseServiceApp.NAMESPACE,
                    new ArenaWinnersPayload(payload.getEventId(), payload.getWinners()));
        }

        Flux.fromIterable(payload.getOutcomes().entrySet())
                .concatMap(entry -> rewards.updateOne(
                        Filters.eq(ID, entry.getKey().toString()),
                        Updates.push(PLACEMENTS, new Document(EVENT_ID, payload.getEventId())
                                .append(PLACE, entry.getValue().getPlace())
                                .append(PARTICIPATION, entry.getValue().isParticipation())),
                        new UpdateOptions().upsert(true)))
                .then()
                .subscribe(
                        null,
                        error -> log.error("Failed to save arena outcomes. eventId={}, outcomes={}",
                                payload.getEventId(), payload.getOutcomes(), error),
                        () -> log.info("Saved arena outcomes. eventId={}, players={}",
                                payload.getEventId(), payload.getOutcomes().size()));
    }

    private void refund(RouletteRefundPayload payload) {
        Mono.from(rewards.updateOne(
                        Filters.eq(ID, payload.getPlayerId().toString()),
                        Updates.push(PLACEMENTS, new Document(ROULETTE_REFUND, true)),
                        new UpdateOptions().upsert(true)))
                .subscribe(
                        null,
                        error -> log.error("Failed to save a roulette refund. playerId={}",
                                payload.getPlayerId(), error));
    }

    /**
     * Marks everything that is not claimed yet and sends it, nothing is removed before the server confirms it.
     */
    private void claim(RealmId realmId, ArenaRewardsPayload payload) {
        String claimId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        FindOneAndUpdateOptions options = new FindOneAndUpdateOptions()
                .arrayFilters(List.of(Filters.or(
                        Filters.exists("open." + CLAIMED_AT, false),
                        Filters.lt("open." + CLAIMED_AT, now - CLAIM_TIMEOUT.toMillis()))))
                .returnDocument(ReturnDocument.AFTER);

        Mono.from(rewards.findOneAndUpdate(
                        Filters.eq(ID, payload.getPlayerId().toString()),
                        Updates.combine(
                                Updates.set(PLACEMENTS + ".$[open]." + CLAIM_ID, claimId),
                                Updates.set(PLACEMENTS + ".$[open]." + CLAIMED_AT, now)),
                        options))
                .map(document -> document.getList(PLACEMENTS, Document.class).stream()
                        .filter(placement -> claimId.equals(placement.getString(CLAIM_ID)))
                        .map(ArenaService::toPlacement)
                        .toList())
                .defaultIfEmpty(List.of())
                .subscribe(
                        placements -> {
                            payload.setClaimId(claimId);
                            payload.setPlacements(placements);
                            socketClient.forward(realmId, payload);
                        },
                        error -> log.error("Failed to claim arena outcomes. playerId={}", payload.getPlayerId(), error));
    }

    private static ArenaRewardsPayload.Placement toPlacement(Document placement) {
        if (placement.getBoolean(ROULETTE_REFUND, false)) {
            return new ArenaRewardsPayload.Placement(null, null, true);
        }
        return new ArenaRewardsPayload.Placement(placement.getString(EVENT_ID),
                new ArenaOutcome(placement.getInteger(PLACE), placement.getBoolean(PARTICIPATION)), false);
    }

    private void acknowledge(ArenaRewardsAckPayload payload) {
        String playerId = payload.getPlayerId().toString();
        Mono<?> update = payload.isDelivered()
                ? remove(playerId, payload.getClaimId())
                : release(playerId, payload.getClaimId());

        update.subscribe(
                null,
                error -> log.error("Failed to acknowledge a claim. playerId={}, claimId={}, delivered={}",
                        playerId, payload.getClaimId(), payload.isDelivered(), error));
    }

    private Mono<?> remove(String playerId, String claimId) {
        return Mono.from(rewards.updateOne(
                        Filters.eq(ID, playerId),
                        Updates.pull(PLACEMENTS, new Document(CLAIM_ID, claimId))))
                .then(Mono.from(rewards.deleteOne(
                        Filters.and(Filters.eq(ID, playerId), Filters.size(PLACEMENTS, 0)))));
    }

    private Mono<?> release(String playerId, String claimId) {
        return Mono.from(rewards.updateOne(
                Filters.eq(ID, playerId),
                Updates.combine(
                        Updates.unset(PLACEMENTS + ".$[claimed]." + CLAIM_ID),
                        Updates.unset(PLACEMENTS + ".$[claimed]." + CLAIMED_AT)),
                new UpdateOptions().arrayFilters(List.of(Filters.eq("claimed." + CLAIM_ID, claimId)))));
    }

}

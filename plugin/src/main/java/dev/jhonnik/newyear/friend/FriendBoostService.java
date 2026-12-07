package dev.jhonnik.newyear.friend;

import java.util.concurrent.CancellationException;
import dev.jhonnik.newyear.friend.config.FriendBoostConfig;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.locate.ILocateService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.social.ISocialService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

@Slf4j
public final class FriendBoostService {

    private final ISocialService socialService;
    private final ILocateService locateService;

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    private volatile FriendBoostConfig config;
    private long nextRefresh;

    public FriendBoostService(ISocialService socialService, ILocateService locateService, FriendBoostConfig config) {
        this.socialService = socialService;
        this.locateService = locateService;
        this.config = config;
        this.nextRefresh = System.nanoTime();
    }

    public void join(UUID playerId) {
        leave(playerId);
        sessions.put(playerId, new Session());

        nextRefresh = System.nanoTime();
    }

    public void leave(UUID playerId) {
        Session session = sessions.remove(playerId);
        if (session != null) {
            cancel(session);
        }
    }

    public void configure(FriendBoostConfig config) {
        sessions.replaceAll((playerId, session) -> {
            cancel(session);
            return new Session();
        });

        this.config = config;
        nextRefresh = System.nanoTime();
    }

    public View getView(UUID playerId) {
        FriendBoostConfig current = config;

        if (!current.isEnabled() || current.getStats().isEmpty()) {
            return View.EMPTY;
        }

        Session session = sessions.get(playerId);
        if (session == null) {
            return View.EMPTY;
        }

        Snapshot snapshot = session.snapshot;
        long maxAge = TimeUnit.SECONDS.toNanos(current.getStaleAfterSeconds());

        if (snapshot == null || System.nanoTime() - snapshot.startedAt() >= maxAge) {
            return View.EMPTY;
        }

        int counted = Math.min(snapshot.friendCount(), current.getMaxFriends());

        return new View(
                snapshot.friendCount(),
                counted,
                1.0 + counted * current.getBonusPerFriend()
        );
    }

    public double getMultiplier(UUID playerId, String statName) {
        if (!config.getStats().contains(statName)) {
            return 1.0;
        }

        return getView(playerId).multiplier();
    }

    public void tick(Supplier<Set<RealmId>> realmIdsSupplier) {
        long now = System.nanoTime();

        sessions.forEach((playerId, session) -> acceptCompleted(playerId, session));

        FriendBoostConfig current = config;

        if (!current.isEnabled() || current.getStats().isEmpty() || sessions.isEmpty() || now - nextRefresh < 0) {
            return;
        }

        nextRefresh = now + TimeUnit.SECONDS.toNanos(
                current.getRefreshSeconds());

        CompletableFuture<Set<UUID>> online;

        try {
            online = loadOnline(realmIdsSupplier.get(), current.getRequestTimeoutSeconds());
        } catch (RuntimeException e) {
            online = CompletableFuture.failedFuture(e);
        }

        CompletableFuture<Set<UUID>> sharedOnline = online;

        sessions.forEach((playerId, session) -> {
            if (session.pending != null) {
                return;
            }

            CompletableFuture<Friends> friends = getFriends(playerId, session, current, now);

            session.pending = friends.thenCombine(
                    sharedOnline,
                    (loadedFriends, players) -> {
                        int count = 0;

                        for (UUID friendId : loadedFriends.ids()) {
                            if (!friendId.equals(playerId) && players.contains(friendId)) {
                                count++;
                            }
                        }

                        return new RefreshResult(loadedFriends, count, now);
                    }
            ).orTimeout(current.getRequestTimeoutSeconds(), TimeUnit.SECONDS);
        });
    }

    private CompletableFuture<Friends> getFriends(
            UUID playerId,
            Session session,
            FriendBoostConfig current,
            long now
    ) {
        Friends cached = session.friends;

        long cacheDuration = TimeUnit.SECONDS.toNanos(
                current.getFriendsCacheSeconds());

        if (cached != null && now - cached.loadedAt() < cacheDuration) {
            return CompletableFuture.completedFuture(cached);
        }

        return loadFriends(
                playerId,
                current,
                now,
                0,
                new HashSet<>()
        ).thenApply(ids -> new Friends(ids, now));
    }

    private CompletableFuture<Set<UUID>> loadFriends(
            UUID playerId,
            FriendBoostConfig current,
            long startedAt,
            int page,
            Set<UUID> collected
    ) {
        long timeout = TimeUnit.SECONDS.toNanos(current.getRequestTimeoutSeconds());

        if (System.nanoTime() - startedAt >= timeout) {
            return CompletableFuture.failedFuture(new TimeoutException("Friend list request timed out"));
        }

        if (page >= current.getMaxPages()) {
            return CompletableFuture.failedFuture(new IllegalStateException("Friend pagination limit exceeded"));
        }

        try {
            return socialService.getFriends(
                    playerId,
                    page * current.getPageSize(),
                    current.getPageSize()
            ).orTimeout(
                    current.getRequestTimeoutSeconds(),
                    TimeUnit.SECONDS
            ).thenComposeAsync(details -> {
                for (var friend : details) {
                    collected.add(friend.getPlayerInfo().getId());
                }

                if (details.size() < current.getPageSize()) {
                    return CompletableFuture.completedFuture(Set.copyOf(collected));
                }

                return loadFriends(
                        playerId,
                        current,
                        startedAt,
                        page + 1,
                        collected
                );
            });
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private CompletableFuture<Set<UUID>> loadOnline(Set<RealmId> realmIds, int timeoutSeconds) {
        if (realmIds.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException("No realms selected for friend boost"));
        }

        try {
            List<CompletableFuture<List<UUID>>> requests = new ArrayList<>();

            for (RealmId realmId : realmIds) {
                requests.add(
                        locateService.getPlayersOnRealm(realmId).orTimeout(timeoutSeconds, TimeUnit.SECONDS)
                );
            }

            return CompletableFuture.allOf(
                    requests.toArray(new CompletableFuture<?>[0])
            ).thenApply(ignored -> {
                Set<UUID> players = new HashSet<>();

                for (var request : requests) {
                    players.addAll(request.join());
                }

                return Set.copyOf(players);
            });
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private void acceptCompleted(UUID playerId, Session session) {
        CompletableFuture<RefreshResult> pending = session.pending;

        if (pending == null || !pending.isDone()) {
            return;
        }

        session.pending = null;

        try {
            RefreshResult result = pending.join();

            session.friends = result.friends();
            session.snapshot = new Snapshot(result.friendCount(), result.startedAt());
        } catch (CompletionException | CancellationException e) {
            session.snapshot = null;

            Throwable cause = e.getCause() == null ? e : e.getCause();

            log.warn(
                    "Friend boost refresh failed. playerId={}",
                    playerId,
                    cause
            );
        }
    }

    public void clear() {
        sessions.values().forEach(FriendBoostService::cancel);
        sessions.clear();
    }

    private static void cancel(Session session) {
        if (session.pending != null) {
            session.pending.cancel(false);
        }
    }

    public record View(int friendCount, int countedFriends, double multiplier) {
        private static final View EMPTY = new View(0, 0, 1.0);
    }

    private record Friends(Set<UUID> ids, long loadedAt) {
    }

    private record Snapshot(int friendCount, long startedAt) {
    }

    private record RefreshResult(Friends friends, int friendCount, long startedAt) {
    }

    private static final class Session {
        private volatile Snapshot snapshot;
        private Friends friends;
        private CompletableFuture<RefreshResult> pending;
    }
}
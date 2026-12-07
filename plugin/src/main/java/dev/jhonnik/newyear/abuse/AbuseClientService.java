package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorPlugin;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Realm side of the abuse feature: mirrors the state owned by the abuse service,
 * exposes the stat multipliers of the running abuse and sends requests to the service.
 */
@Slf4j
public final class AbuseClientService {

    private static final int SNAPSHOT_ATTEMPTS = 6;
    private static final long SNAPSHOT_RETRY_SECONDS = 15;

    private final ConfigSupplier<AbuseConfig> config;
    private final AbuseDisplayService displayService;
    private final ISocketClient socketClient;

    private final List<Consumer<AbuseSnapshot>> stateListeners = new CopyOnWriteArrayList<>();

    private final BiConsumer<RealmId, AbuseRollPayload> rollListener = (_, payload) ->
            MinecraftServer.SERVER.postToMainThread(() -> roll(payload));
    private final BiConsumer<RealmId, AbuseStatePayload> stateListener = (_, payload) ->
            MinecraftServer.SERVER.postToMainThread(() -> apply(payload.getSnapshot()));

    private volatile AbuseSnapshot snapshot = new AbuseSnapshot();

    public AbuseClientService(ConfigSupplier<AbuseConfig> config,
                              AbuseDisplayService displayService,
                              ISocketClient socketClient) {
        this.config = config;
        this.displayService = displayService;
        this.socketClient = socketClient;
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(AbuseStatePayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                Capability.builder()
                        .className(AbuseRollPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                // Responses of the service come back to this realm as notifications, like for ManualStartPayload.
                Capability.builder()
                        .className(AbuseRequestPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                Capability.builder()
                        .className(AbuseSnapshotRequestPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );

        socketClient.addListener(AbuseRollPayload.class, rollListener);
        socketClient.addListener(AbuseStatePayload.class, stateListener);

        requestSnapshot(1);
    }

    public void destroy() {
        socketClient.removeListener(AbuseRollPayload.class, rollListener);
        socketClient.removeListener(AbuseStatePayload.class, stateListener);
        stateListeners.clear();
    }

    private void roll(AbuseRollPayload payload) {
        displayService.roll(payload);
    }

    /**
     * Asks the service for its state. The service may start later than this realm or restart on its
     * own, so a failed request is retried a few times.
     */
    private void requestSnapshot(int attempt) {
        socketClient.<AbuseSnapshotRequestPayload>writeAndAwaitResponse(
                        SimulatorPlugin.NAMESPACE, new AbuseSnapshotRequestPayload())
                .thenAccept(response -> MinecraftServer.SERVER.postToMainThread(() -> apply(response.getSnapshot())))
                .exceptionally(e -> {
                    if (attempt >= SNAPSHOT_ATTEMPTS) {
                        log.warn("Failed to load abuse state, the abuse service may be disabled. attempts={}, message={}",
                                attempt, e.getMessage());
                        return null;
                    }

                    log.info("Abuse state is not available yet, retrying. attempt={}, message={}", attempt, e.getMessage());
                    CompletableFuture.delayedExecutor(SNAPSHOT_RETRY_SECONDS, TimeUnit.SECONDS)
                            .execute(() -> requestSnapshot(attempt + 1));
                    return null;
                });
    }

    private void apply(AbuseSnapshot newSnapshot) {
        if (newSnapshot == null) {
            return;
        }

        this.snapshot = newSnapshot;
        displayService.update(newSnapshot);
        for (Consumer<AbuseSnapshot> listener : stateListeners) {
            listener.accept(newSnapshot);
        }
    }

    /**
     * Enables event registration invites for arena abuses. Without it arena abuses still run,
     * players just are not prompted.
     */
    public void setMessageService(MessageService messageService) {
        displayService.setMessageService(messageService);
    }

    /**
     * Called on the main thread with every state the service sends.
     */
    public void addStateListener(Consumer<AbuseSnapshot> listener) {
        stateListeners.add(listener);
    }

    /**
     * Remembers whether the player is registered, their next invite says so.
     */
    public void setInviteRegistered(org.bukkit.entity.Player player, boolean registered) {
        displayService.setRegistered(player, registered);
    }

    /**
     * Shows everybody how many players are on the list.
     */
    public void updateInviteCounts(int registeredCount) {
        displayService.updateCounts(registeredCount);
    }

    public AbuseSnapshot getSnapshot() {
        return snapshot;
    }

    public Optional<AbuseProperties> getActive() {
        AbuseConfig abuseConfig = config.get();
        AbuseSnapshot current = snapshot;
        if (!abuseConfig.isEnabled() || !current.active()) {
            return Optional.empty();
        }
        return abuseConfig.find(current.getAbuseId());
    }

    /**
     * Combined multiplier of the running abuse for the stat, {@code 1.0} when none applies.
     */
    public double getMultiplier(String statName) {
        return getActive()
                .map(abuse -> abuse.getModifiers().getOrDefault(statName, 1.0))
                .orElse(1.0);
    }

    public CompletableFuture<AbuseResponse> request(AbuseRequestPayload.Action action,
                                             String abuseId,
                                             boolean force,
                                             UUID playerId) {
        return requestWithDetails(action, abuseId, force, playerId).thenApply(AbuseRequestPayload::getResponse);
    }

    public CompletableFuture<AbuseRequestPayload> requestWithDetails(AbuseRequestPayload.Action action,
                                                                     String abuseId,
                                                                     boolean force,
                                                                     UUID playerId) {
        return socketClient.writeAndAwaitResponse(
                SimulatorPlugin.NAMESPACE, new AbuseRequestPayload(action, abuseId, force, playerId));
    }

}

package dev.jhonnik.newyear.friend;

import dev.jhonnik.newyear.friend.config.FriendBoostConfig;
import dev.jhonnik.newyear.friend.listener.FriendBoostListener;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.AppModule;
import gg.cristalix.wada.Wada;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.locate.ILocateService;
import ru.cristalix.core.locate.LocateService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.social.ISocialService;
import ru.cristalix.core.social.SocialService;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
public final class FriendBoostModule implements AppModule {

    private final Plugin plugin;
    private final ConfigSupplier<FriendBoostConfig> configSupplier;
    private final AtomicBoolean reloadRequested = new AtomicBoolean();

    @Getter
    private FriendBoostService service;

    private FriendBoostDisplayService displayService;
    private FriendBoostListener listener;
    private IRealmService realmService;
    private FriendBoostConfig activeConfig;
    private BukkitTask task;

    private CompletableFuture<Void> realmMapRequest;
    private boolean realmMapReady;
    private long nextRealmMapAttempt;

    public FriendBoostModule(Plugin plugin, ConfigSupplier<FriendBoostConfig> configSupplier) {
        this.plugin = plugin;
        this.configSupplier = configSupplier;
    }

    @Override
    public void init() {
        activeConfig = configSupplier.get();
        validate(activeConfig);

        CoreApi coreApi = CoreApi.get();

        ISocialService socialService = coreApi.getServices().stream()
                .filter(ISocialService.class::isInstance)
                .map(ISocialService.class::cast)
                .findFirst()
                .orElseGet(() -> {
                    ISocialService created = new SocialService(coreApi.getSocketClient());

                    coreApi.registerService(ISocialService.class, created);
                    return created;
                });

        ILocateService locateService = coreApi.getServices().stream()
                .filter(ILocateService.class::isInstance)
                .map(ILocateService.class::cast)
                .findFirst()
                .orElseGet(() -> {
                    ILocateService created = new LocateService(coreApi.getSocketClient());

                    coreApi.registerService(ILocateService.class, created);
                    return created;
                });

        realmService = IRealmService.get();
        realmMapReady = false;
        nextRealmMapAttempt = System.nanoTime();

        service = new FriendBoostService(
                socialService,
                locateService,
                activeConfig
        );

        displayService = new FriendBoostDisplayService(
                service,
                Wada.get().getBoosterManager(),
                activeConfig
        );

        listener = new FriendBoostListener(service, displayService);

        Bukkit.getPluginManager().registerEvents(listener, plugin);

        Bukkit.getOnlinePlayers().forEach(player -> service.join(player.getUniqueId()));

        configSupplier.onReload(ignored -> reloadRequested.set(true));

        task = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::tick,
                1L,
                20L
        );
    }

    private void tick() {
        if (reloadRequested.getAndSet(false)) {
            applyConfig();
        }

        refreshRealmMap();

        if (realmMapReady) {
            service.tick(this::resolveRealmIds);
        }

        displayService.tick();
    }

    private void refreshRealmMap() {
        long now = System.nanoTime();

        if (realmMapRequest != null) {
            if (!realmMapRequest.isDone()) {
                return;
            }

            CompletableFuture<Void> completed = realmMapRequest;
            realmMapRequest = null;

            try {
                completed.join();
                realmMapReady = true;

                nextRealmMapAttempt = now + TimeUnit.MINUTES.toNanos(1);

                log.info(
                        "Friend boost realm map loaded. currentRealm={}, "
                                + "knownTypes={}, selectedRealms={}",
                        realmService.getCurrentRealmInfo().getRealmId(),
                        realmService.getRealmTypes(),
                        resolveRealmIds()
                );
            } catch (CompletionException e) {
                nextRealmMapAttempt = now + TimeUnit.SECONDS.toNanos(activeConfig.getRefreshSeconds());

                log.warn(
                        "Friend boost realm map load failed.",
                        e.getCause() == null ? e : e.getCause()
                );
            }

            return;
        }

        if (now - nextRealmMapAttempt < 0) {
            return;
        }

        try {
            realmMapRequest = realmService.fillRealmMap()
                    .orTimeout(activeConfig.getRequestTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            nextRealmMapAttempt = now + TimeUnit.SECONDS.toNanos(activeConfig.getRefreshSeconds());

            log.warn("Friend boost realm map request failed.", e);
        }
    }

    private void applyConfig() {
        try {
            FriendBoostConfig updated = configSupplier.get();
            validate(updated);

            service.configure(updated);
            displayService.configure(updated);
            activeConfig = updated;

            log.info("Friend boost config reloaded.");
        } catch (Exception e) {
            log.error("Friend boost config reload failed.", e);
        }
    }

    private static void validate(FriendBoostConfig config) {
        if (!config.isSettingsValid()) {
            throw new IllegalArgumentException("Invalid friend boost timing or multiplier");
        }

        FriendBoostDisplayService.requireColor(config);
    }

    private Set<RealmId> resolveRealmIds() {
        Set<String> types = activeConfig.getRealmTypes();

        if (types.isEmpty()) {
            types = Set.of(
                    realmService.getCurrentRealmInfo()
                            .getRealmId()
                            .getTypeName()
            );
        }

        Set<RealmId> result = new HashSet<>();

        for (String type : types) {
            var candidates = realmService.getRealmsOfType(type);

            if (candidates.isEmpty()) {
                log.warn("No friend boost realm candidates. type={}", type);
            }

            for (var realm : candidates) {
                RealmId realmId = realm.getRealmId();

                boolean excludedById = activeConfig.getExcludedRealmIds()
                        .contains(realmId.getId());

                boolean excludedAsLobby = activeConfig.isExcludeLobbyRealms()
                        && realm.isLobbyServer();

                log.info(
                        "Friend boost realm candidate. realmId={}, lobbyServer={}, excludedById={}, excludedAsLobby={}",
                        realmId,
                        realm.isLobbyServer(),
                        excludedById,
                        excludedAsLobby
                );

                if (!excludedById && !excludedAsLobby) {
                    result.add(realmId);
                }
            }
        }

        return Set.copyOf(result);
    }

    @Override
    public void destroy() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        if (listener != null) {
            HandlerList.unregisterAll(listener);
        }

        if (realmMapRequest != null) {
            realmMapRequest.cancel(false);
            realmMapRequest = null;
        }

        if (displayService != null) {
            displayService.clear();
        }

        if (service != null) {
            service.clear();
        }
    }
}
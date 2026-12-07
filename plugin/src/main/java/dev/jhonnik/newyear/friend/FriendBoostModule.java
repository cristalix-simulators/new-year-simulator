package dev.jhonnik.newyear.friend;

import dev.jhonnik.newyear.friend.config.FriendBoostConfig;
import dev.jhonnik.newyear.friend.listener.FriendBoostListener;
import dev.jhonnik.newyear.util.ModuleScheduler;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.AppModule;
import gg.cristalix.wada.Wada;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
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

@Slf4j
public final class FriendBoostModule implements AppModule {

    private final Plugin plugin;
    private final ConfigSupplier<FriendBoostConfig> configSupplier;
    private final ModuleScheduler scheduler;

    @Getter
    private FriendBoostService service;

    private FriendBoostDisplayService displayService;
    private FriendBoostListener listener;
    private IRealmService realmService;
    private FriendBoostConfig activeConfig;

    private CompletableFuture<Void> realmMapRequest;
    private boolean realmMapReady;
    private long nextRealmMapAttempt;

    public FriendBoostModule(Plugin plugin, ConfigSupplier<FriendBoostConfig> configSupplier) {
        this.plugin = plugin;
        this.configSupplier = configSupplier;
        this.scheduler = new ModuleScheduler(plugin);
    }

    @Override
    public void init() {
        activeConfig = configSupplier.get();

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

        configSupplier.onReload(ignored -> scheduler.run(this::applyConfig));

        scheduler.repeat(this::tick, 1L, 20L);
    }

    private void tick() {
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
        } catch (RuntimeException e) {
            // The realm service fails at once when the socket is not connected; the next attempt is scheduled.
            nextRealmMapAttempt = now + TimeUnit.SECONDS.toNanos(activeConfig.getRefreshSeconds());

            log.warn("Friend boost realm map request failed.", e);
        }
    }

    /**
     * The config module validated the new config before it went live, see the {@code @AssertTrue} checks.
     */
    private void applyConfig() {
        FriendBoostConfig updated = configSupplier.get();

        service.configure(updated);
        displayService.configure(updated);
        activeConfig = updated;

        log.info("Friend boost config reloaded.");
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

            for (var realm : candidates) {
                RealmId realmId = realm.getRealmId();

                boolean excludedById = activeConfig.getExcludedRealmIds().contains(realmId.getId());

                boolean excludedAsLobby = activeConfig.isExcludeLobbyRealms() && realm.isLobbyServer();

                if (!excludedById && !excludedAsLobby) {
                    result.add(realmId);
                }
            }
        }

        return Set.copyOf(result);
    }

    @Override
    public void destroy() {
        scheduler.cancelAll();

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
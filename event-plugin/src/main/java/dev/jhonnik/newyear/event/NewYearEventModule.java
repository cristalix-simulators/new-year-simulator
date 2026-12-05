package dev.jhonnik.newyear.event;

import dev.jhonnik.newyear.abuse.arena.ArenaRealm;
import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.config.NewYearEventConfigModule;
import dev.jhonnik.newyear.event.hydra.FrostHydraArena;
import dev.jhonnik.newyear.event.race.SleighRaceArena;
import dev.jhonnik.newyear.event.sumo.SnowSumoArena;
import dev.matswuuu.message.queue.DeferredMessageHandler;
import dev.matswuuu.message.queue.QueueInfo;
import dev.matswuuu.simulator.AbstractModule;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.config.command.ReloadConfigCommand;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.notification.EventNotificationService;
import dev.matswuuu.simulator.event.player.GlobalPlayerInitializer;
import dev.matswuuu.simulator.event.player.listener.GlobalPlayerJoinEventListener;
import dev.matswuuu.simulator.permission.PermissionListener;
import dev.matswuuu.simulator.permission.PermissionService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.world.WorldLoader;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapService;
import ru.cristalix.core.multiarena.ArenaData;
import ru.cristalix.core.multiarena.IArenaController;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.tab.ITabService;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

/**
 * Wires the arena realm and creates the arenas the abuse service asks for.
 *
 * <p>It does not use the event module of the core: that one listens to the arena name shared by all simulators.
 */
public final class NewYearEventModule extends AbstractModule<NewYearEventConfigModule> {

    private PermissionService permissionService;
    private ResourcePackService resourcePackService;
    private WorldLoader worldLoader;

    public NewYearEventModule(NewYearEventPlugin plugin,
                              ObjectMapper objectMapper,
                              NewYearEventConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    public void preInit() {
        CoreApi coreApi = CoreApi.get();
        IMapService mapService = new MapService();
        coreApi.registerService(IMapService.class, mapService);
        ICdnCacheService cdnCacheService = new CdnCacheService(coreApi.getSocketClient());
        coreApi.registerService(ICdnCacheService.class, cdnCacheService);

        this.permissionService = new PermissionService(IPermissionService.get(), configModule.getPermissionConfig());
        this.resourcePackService = new ResourcePackService(executor, cdnCacheService, configModule.getResourcePackConfig());
        // One loader for all arenas: every loader adds its own global packet handler.
        this.worldLoader = new WorldLoader(mapService);
        new EventNotificationService();
    }

    @Override
    public void postInit() {

    }

    @Override
    protected void registerBeans() {
        CoreApi coreApi = CoreApi.get();
        ArenaServices services = new ArenaServices((NewYearEventPlugin) plugin, objectMapper, worldLoader,
                coreApi.getSocketClient(), coreApi.getService(ITransferService.class));
        IArenaController<EventArena<?>> arenaController =
                coreApi.getService(IMultiArenaService.class).getArenaController();
        arenaController.setCreateHandler(ArenaRealm.arenaName(SimulatorPlugin.PROFILE),
                data -> createArena(services, data));
    }

    private EventArena<?> createArena(ArenaServices services, ArenaData data) {
        String type = data.getInfo().getType();
        if (type.equals(configModule.getSnowSumoConfigModule().getEventId())) {
            return new SnowSumoArena(services, data, configModule.getSnowSumoConfigModule());
        }
        if (type.equals(configModule.getSleighRaceConfigModule().getEventId())) {
            return new SleighRaceArena(services, data, configModule.getSleighRaceConfigModule());
        }
        if (type.equals(configModule.getFrostHydraConfigModule().getEventId())) {
            return new FrostHydraArena(services, data, configModule.getFrostHydraConfigModule());
        }
        throw new IllegalStateException("No arena for the event type: %s".formatted(type));
    }

    @Override
    protected void registerEventListeners() {
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        // Fires ModLoadedEvent and holds the messages of a player until their mod is ready, as on the game servers.
        DeferredMessageHandler messageHandler = new DeferredMessageHandler(plugin, "sim:mod-loaded");
        messageHandler.addQueueInfo(new QueueInfo("sim", Set.of("simulator-mod"), QueueInfo.Action.PASS));
        pluginManager.registerEvents(messageHandler, plugin);
        pluginManager.registerEvents(new PermissionListener(permissionService, plugin, ITabService.get()), plugin);
        pluginManager.registerEvents(new GlobalPlayerJoinEventListener(
                new GlobalPlayerInitializer(resourcePackService) {
                }), plugin);
    }

    @Override
    protected void registerCommands() {
        CoreApi.get().getService(IBukkitCommanderService.class)
                .registerCommand(new ReloadConfigCommand(executor, configModule.getConfigService()));
    }

    @Override
    public void init() {
        IRealmService realmService = IRealmService.get();
        new RealmInitializer(realmService, configModule.getRealmConfig());
        super.init();
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
    }

}

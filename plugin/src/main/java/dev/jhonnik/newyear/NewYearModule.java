package dev.jhonnik.newyear;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.ArtifactFactory;
import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.artifact.inventory.ArtifactSelectableItemUpdateListener;
import dev.jhonnik.newyear.artifact.inventory.DeleteArtifactsListener;
import dev.jhonnik.newyear.artifact.inventory.RequestLoadArtifactsListener;
import dev.jhonnik.newyear.artifact.inventory.RequestSortingStatsArtifactsListener;
import dev.jhonnik.newyear.artifact.persistence.ArtifactDocument;
import dev.jhonnik.newyear.cat.CatService;
import dev.jhonnik.newyear.cat.donate.CatDonateProcessor;
import dev.jhonnik.newyear.cat.listener.CatPayloadListener;
import dev.jhonnik.newyear.command.GiveArtifactCommand;
import dev.jhonnik.newyear.command.GiveResourceCommand;
import dev.jhonnik.newyear.command.NyeCdnCommand;
import dev.jhonnik.newyear.command.NyeOnlineCommand;
import dev.jhonnik.newyear.command.NyeStaffCommand;
import dev.jhonnik.newyear.command.NyeSendCommand;
import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightPhaseCommand;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.daynight.DayNightStateSender;
import dev.jhonnik.newyear.donate.ResetDonateCommand;
import dev.jhonnik.newyear.elf.*;
import dev.jhonnik.newyear.elf.donate.ElfEnergyDonateProcessor;
import dev.jhonnik.newyear.elf.donate.ElfOfflineWorkDonateProcessor;
import dev.jhonnik.newyear.elf.donate.ExtraElfSlotDonateProcessor;
import dev.jhonnik.newyear.elf.menu.ElfMenuActionPayloadListener;
import dev.jhonnik.newyear.elf.menu.ElfMenuUpdateService;
import dev.jhonnik.newyear.elf.menu.ElfMenuViewService;
import dev.jhonnik.newyear.elf.menu.OpenElfEntityMenuPayload;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerBloomService;
import dev.jhonnik.newyear.flower.FlowerFactory;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.attack.FlowerAttackPayloadListener;
import dev.jhonnik.newyear.flower.attack.FlowerAttackService;
import dev.jhonnik.newyear.flower.persistent.FlowerDocument;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.fortune.FortuneWheelService;
import dev.jhonnik.newyear.friend.FriendBoostService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.button.ClickGiftCraftButtonPayloadListener;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonManager;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenu;
import dev.jhonnik.newyear.gift.delivery.*;
import dev.jhonnik.newyear.gift.delivery.listener.GiftThrowInputPayloadListener;
import dev.jhonnik.newyear.gift.delivery.listener.SelectDeliveryGiftPayloadListener;
import dev.jhonnik.newyear.gift.delivery.order.DeliveryHistoryService;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderCatalog;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.gift.delivery.order.history.DeliveryHistoryRepository;
import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersCommand;
import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersMenuService;
import dev.jhonnik.newyear.gift.delivery.order.menu.listener.OrdersMenuRequestListener;
import dev.jhonnik.newyear.gift.inventory.DeleteGiftsListener;
import dev.jhonnik.newyear.gift.inventory.RequestLoadGiftsListener;
import dev.jhonnik.newyear.gift.inventory.donate.GiftInventoryDonateProcessor;
import dev.jhonnik.newyear.gift.storage.*;
import dev.jhonnik.newyear.gift.storage.donate.GiftStorageDonateProcessor;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.gift.upgrade.listener.GiftUpgradePayloadListener;
import dev.jhonnik.newyear.glossary.ToyGlossaryDetailsProvider;
import dev.jhonnik.newyear.glossary.listener.ToyGlossaryItemsPayloadListener;
import dev.jhonnik.newyear.guide.GuideGiftConfigValidator;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.guide.GuideGiftStageHandler;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirementHandler;
import dev.jhonnik.newyear.guide.requirement.HaveGuideItemRequirementHandler;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paint.PaintFactory;
import dev.jhonnik.newyear.paint.persistent.PaintDocument;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.paper.PaperFactory;
import dev.jhonnik.newyear.paper.persistent.PaperDocument;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.patron.command.PatronAdminCommand;
import dev.jhonnik.newyear.patron.donate.PatronKeyDonateProcessor;
import dev.jhonnik.newyear.patron.donate.PatronSlotDonateProcessor;
import dev.jhonnik.newyear.patron.listener.PatronNpcListener;
import dev.jhonnik.newyear.patron.listener.PatronPayloadListener;
import dev.jhonnik.newyear.patron.listener.PatronPlayerQuitListener;
import dev.jhonnik.newyear.player.*;
import dev.jhonnik.newyear.player.donate.InventoryExpansionDonateProcessor;
import dev.jhonnik.newyear.player.inventory.RequestLoadResourcesListener;
import dev.jhonnik.newyear.rebirth.GiveRebirthPointsCommand;
import dev.jhonnik.newyear.rebirth.NewYearRebornHandler;
import dev.jhonnik.newyear.rebirth.SetRebirthCommand;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerStations;
import dev.jhonnik.newyear.recycler.donate.RecyclerOfflineDonateProcessor;
import dev.jhonnik.newyear.recycler.donate.RecyclerSpeedDonateProcessor;
import dev.jhonnik.newyear.santa.SantaService;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuService;
import dev.jhonnik.newyear.santa.menu.listener.ContributeSantaBagRequestListener;
import dev.jhonnik.newyear.santa.menu.listener.OpenSantaBagRequestListener;
import dev.jhonnik.newyear.santa.roll.SantaDropService;
import dev.jhonnik.newyear.santa.roll.listener.PickupSantaDropRequestListener;
import dev.jhonnik.newyear.santa.visual.SantaVisualService;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.jhonnik.newyear.sound.NewYearSoundService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolFactory;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.donate.ToolDonateProcessor;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
import dev.jhonnik.newyear.tool.upgrade.PlayerFlexibleNpcInteractToolUpgradeListener;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeMenu;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeViewFactory;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyFactory;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.jhonnik.newyear.toy.inventory.DeleteToysListener;
import dev.jhonnik.newyear.toy.inventory.RequestLoadToysListener;
import dev.jhonnik.newyear.toy.machine.ToyMachineService;
import dev.jhonnik.newyear.toy.machine.ToyMachineUsePayloadListener;
import dev.jhonnik.newyear.toy.machine.donate.ToyMachineDonateProcessor;
import dev.jhonnik.newyear.toy.persistent.ToyDocument;
import dev.jhonnik.newyear.tree.*;
import dev.jhonnik.newyear.tree.listener.TreeAttackPayloadListener;
import dev.jhonnik.newyear.tree.structure.TreePlacementService;
import dev.jhonnik.newyear.tree.structure.TreeStructureFactory;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.jhonnik.newyear.tree.wood.WoodFactory;
import dev.jhonnik.newyear.tree.wood.config.persistent.WoodDocument;
import dev.jhonnik.newyear.ui.MenuThemeSyncService;
import dev.jhonnik.newyear.ui.listener.MenuThemeListener;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftService;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperFactory;
import dev.jhonnik.newyear.wrappingpaper.button.ClickWrappingPaperCraftButtonPayloadListener;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonManager;
import dev.jhonnik.newyear.wrappingpaper.menu.WrappingPaperCraftMenu;
import dev.jhonnik.newyear.wrappingpaper.persistent.WrappingPaperDocument;
import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.glossary.GlossaryCategory;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.settings.listener.PlayerSettingsUpdatePayloadListener;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import ru.cristalix.core.online.IOnlineService;
import ru.cristalix.core.online.OnlineService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.Collection;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

@Slf4j
@Getter
public final class NewYearModule extends SimulatorModule<NewYearConfigModule> {

    private final MongoDatabase database;
    private final FriendBoostService friendBoostService;

    private MenuThemeSyncService menuThemeSyncService;

    private FlowerService flowerService;
    private ArtifactService artifactService;
    private FlowerAttackService flowerAttackService;
    private ToolService toolService;
    private ZoneToolService zoneToolService;
    private ToolUpgradeViewFactory toolUpgradeViewFactory;
    private ToolUpgradeMenu toolUpgradeMenu;
    private TreeStructureFactory treeStructureFactory;
    private TreePlacementService treePlacementService;
    private TreeToolStatsService treeToolStatsService;
    private TreeService treeService;
    private TreeHitService treeHitService;
    private TreeAttackService treeAttackService;
    private RecyclerService recyclerService;
    private ToyMachineService toyMachineService;
    private WrappingPaperCraftService wrappingPaperCraftService;
    private GiftStorageService giftStorageService;
    private WrappingPaperCraftMenu wrappingPaperCraftMenu;
    private WrappingPaperCraftButtonManager wrappingPaperCraftButtonManager;
    private GiftStorageMenu giftStorageMenu;
    private GiftStorageStationService giftStorageStationService;
    private GiftFactory giftFactory;
    private GiftCraftService giftCraftService;
    private GiftCraftButtonManager giftCraftButtonManager;
    private GiftCraftMenu giftCraftMenu;
    private DayNightService dayNightService;
    private GiftDeliveryService giftDeliveryService;
    private ChimneyMarkerService chimneyMarkerService;
    private SnowflakeService snowflakeService;
    private TreeSnowflakeContributionService treeSnowflakeContributionService;
    private ElfWorkforceService elfWorkforceService;
    private ElfStatsService elfStatsService;
    private ElfSimulationService elfSimulationService;
    private ElfManagementService elfManagementService;
    private ElfMenuViewService elfMenuViewService;
    private ElfMenuUpdateService elfMenuUpdateService;
    private ElfVisualService elfVisualService;
    private NewYearStatService newYearStatService;
    private GiftUpgradeService giftUpgradeService;
    private SantaService santaService;
    private SantaVisualService santaVisualService;
    private SantaBagMenuService santaBagMenuService;
    private SantaDropService santaDropService;
    private GiftSelectionService giftSelectionService;
    private GiftThrowService giftThrowService;
    private GiftOrderService giftOrderService;
    private DeliveryHistoryService deliveryHistoryService;
    private OrdersMenuService ordersMenuService;
    private FortuneWheelService fortuneWheelService;
    private PatronService patronService;
    private CatService catService;
    private NewYearSoundService soundService;

    public NewYearModule(
            Plugin plugin,
            ObjectMapper objectMapper,
            NewYearConfigModule configModule,
            MongoDatabase database,
            FriendBoostService friendBoostService
    ) {
        super(plugin, objectMapper, configModule);
        this.database = database;
        this.friendBoostService = friendBoostService;
    }

    @Override
    protected SimulatorPlayerFactory<?> getPlayerFactory() {
        return new NewYearPlayerFactory();
    }

    @Override
    protected SimulatorPlayerService<?> getPlayerService() {
        return new NewYearPlayerService(donateService, configModule.getPlayerConfig());
    }

    @Override
    protected SimulatorPlayerInitializer<?> getPlayerInitializer() {
        return new NewYearPlayerInitializer(
                worldService,
                playerService,
                resourcePackService,
                statService,
                gameObjectService,
                auraService,
                petService,
                perkService,
                eventService,
                settingsService,
                notificationService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                guideService,
                battlePassService,
                questService,
                boosterService,
                rebirthService,
                talentService,
                vipService,
                chatService,
                leaderboardService,
                flowerService,
                flowerAttackService,
                toolService,
                zoneToolService,
                treeService,
                treeAttackService,
                wrappingPaperCraftService,
                giftStorageService,
                giftCraftService,
                new NewYearOfflineSimulationService(elfSimulationService, recyclerService),
                elfVisualService,
                giftUpgradeService,
                giftSelectionService,
                giftThrowService,
                patronService,
                artifactService
        );
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        soundService = new NewYearSoundService(configModule.getSoundConfig(), messageService);
        configModule.getSoundConfig().onReload(ignored ->
                Bukkit.getScheduler().runTask(plugin, soundService::reload)
        );

        CoreApi coreApi = CoreApi.get();

        if (coreApi.getService(ICdnCacheService.class) == null) {
            coreApi.registerService(ICdnCacheService.class, new CdnCacheService(coreApi.getSocketClient()));
        }

        GuideGiftConfigValidator.validate(configModule.getGuideConfig().get(), configModule.getGiftDeliveryConfig().get());

        configModule.getGuideConfig().onReload(guideConfig ->
                GuideGiftConfigValidator.validate(guideConfig, configModule.getGiftDeliveryConfig().get())
        );

        configModule.getGiftDeliveryConfig().onReload(deliveryConfig ->
                GuideGiftConfigValidator.validate(configModule.getGuideConfig().get(), deliveryConfig)
        );

        GuideGiftService guideGiftService = new GuideGiftService(guideService);

        guideService.registerStageHandler(new GuideGiftStageHandler(guideGiftService));

        requirementService.registerHandler(new HaveGuideItemRequirementHandler());
        requirementService.registerHandler(new DeliverGuideGiftRequirementHandler());

        this.menuThemeSyncService = new MenuThemeSyncService(configModule.getMenuThemeConfig(), messageService);
        configModule.getMenuThemeConfig().onReload(ignored ->
                Bukkit.getScheduler().runTask(plugin, menuThemeSyncService::sendToAll)
        );

        NewYearPlayerService newYearPlayerService = (NewYearPlayerService) playerService;
        this.newYearStatService = new NewYearStatService(boosterService, friendBoostService);

        this.patronService = new PatronService(
                configModule.getPatronConfig(),
                messageService,
                statService
        );

        donateService.registerProcessor(new PatronKeyDonateProcessor(patronService));
        donateService.registerProcessor(new PatronSlotDonateProcessor(patronService));

        configModule.getPatronConfig().onReload(ignored ->
                Bukkit.getScheduler().runTask(plugin, patronService::reload)
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                patronService::tick,
                20L,
                10L
        );

        catService = new CatService(configModule.getCatConfig(), playerService, messageService, donateService);

        donateService.registerProcessor(new CatDonateProcessor(catService));

        configModule.getCatConfig().onReload(ignored ->
                Bukkit.getScheduler().runTask(plugin, catService::reload)
        );

        this.giftUpgradeService = new GiftUpgradeService(newYearPlayerService, messageService);

        this.elfStatsService = new ElfStatsService();

        this.snowflakeService = new SnowflakeService(configModule.getSnowflakesConfig(), newYearStatService);

        this.dayNightService = new DayNightService(configModule.getDayNightConfig());
        dayNightService.addPhaseChangeListener(phase -> {
            String sound = phase == DayNightPhase.DAY ? "day_start" : "night_start";

            for (Player player : Bukkit.getOnlinePlayers()) {
                soundService.play(
                        player,
                        sound,
                        1.0f,
                        1.0f
                );
            }
        });

        DeliveryHistoryRepository historyRepository = new DeliveryHistoryRepository(
                database,
                configModule.getMongoConfig().get().getPlayerCollection() + "_delivery_history",
                objectMapper
        );

        historyRepository.createIndexes().exceptionally(error -> {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Failed to create delivery history indexes",
                    error
            );
            return null;
        });

        this.deliveryHistoryService = new DeliveryHistoryService(
                historyRepository
        );

        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
                NewYearPlayer player = bukkitPlayer.getBungeePlayer();

                if (player != null) {
                    deliveryHistoryService.flush(player);
                }
            }
        }, 100L, 100L);

        this.giftOrderService = new GiftOrderService(
                dayNightService,
                worldService,
                player -> giftDeliveryService.getOrderCandidates(player),
                configModule.getGiftDeliveryConfig(),
                messageService,
                deliveryHistoryService,
                new GiftOrderCatalog(
                        worldService, gameObjectService,
                        configModule.getToyConfig(), configModule.getToyMachineConfig(),
                        configModule.getGiftConfig(), configModule.getGiftCraftConfig(),
                        configModule.getWrappingPaperCraftConfig()
                )
        );

        this.giftDeliveryService = new GiftDeliveryService(
                dayNightService,
                worldService,
                newYearPlayerService,
                configModule.getGiftDeliveryConfig(),
                newYearStatService,
                giftOrderService,
                deliveryHistoryService,
                guideGiftService,
                soundService
        );

        this.ordersMenuService = new OrdersMenuService(
                dayNightService,
                giftDeliveryService,
                giftOrderService,
                deliveryHistoryService,
                messageService
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                giftOrderService::tick,
                1L,
                5L
        );

        this.chimneyMarkerService = new ChimneyMarkerService(
                giftDeliveryService,
                configModule.getGiftDeliveryConfig(),
                giftOrderService
        );

        this.giftSelectionService = new GiftSelectionService(
                messageService,
                dayNightService,
                player -> zoneToolService != null && zoneToolService.isInToolZone(player),
                guideGiftService
        );
        Bukkit.getScheduler().runTaskTimer(
                plugin,
                giftSelectionService::tick,
                1L,
                5L
        );

        GiftDeliveryHitService giftDeliveryHitService = new GiftDeliveryHitService(giftDeliveryService, giftOrderService);

        this.giftThrowService = new GiftThrowService(
                giftSelectionService,
                giftDeliveryService,
                chimneyMarkerService,
                new GiftThrowCollisionService(),
                dayNightService,
                giftDeliveryHitService,
                configModule.getGiftDeliveryConfig(),
                messageService,
                guideGiftService
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                giftThrowService::tick,
                1L,
                1L
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                chimneyMarkerService::tick,
                20L,
                20L
        );

        DayNightStateSender dayNightStateSender = new DayNightStateSender(
                dayNightService,
                configModule.getDayNightConfig(),
                messageService
        );
        Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    DayNightPhase phase = dayNightService.getCurrentPhase();
                    long time = phase == DayNightPhase.DAY ? 6000L : 18000L;

                    for (var simulatorWorld : worldService.getWorlds()) {
                        var world = simulatorWorld.getMap().getWorld();

                        if (!"false".equals(world.getGameRuleValue("doDaylightCycle"))) {
                            world.setGameRuleValue("doDaylightCycle", "false");
                        }

                        if (world.getTime() != time) {
                            world.setTime(time);
                        }
                    }

                    dayNightStateSender.sendToAll();
                },
                1L,
                20L
        );

        this.giftStorageService = new GiftStorageService(
                newYearPlayerService,
                gameObjectService
        );

        this.giftStorageMenu = new GiftStorageMenu(
                giftStorageService,
                messageService
        );

        this.giftStorageStationService = new GiftStorageStationService(
                worldService,
                visualObjectService,
                giftStorageMenu,
                configModule.getGiftStorageConfig()
        );
        giftStorageStationService.register();
        donateService.registerProcessor(new GiftStorageDonateProcessor(perkService, giftStorageStationService));
        donateService.registerProcessor(new InventoryExpansionDonateProcessor(perkService));
        donateService.registerProcessor(new GiftInventoryDonateProcessor(perkService));

        GameObject.REGISTRY.registerSubtype(Wood.TYPE, Wood.class);
        GameObjectDocument.REGISTRY.registerSubtype(Wood.TYPE, WoodDocument.class);
        gameObjectService.registerConfig(configModule.getWoodConfig());
        gameObjectService.registerFactory(new WoodFactory());

        GameObject.REGISTRY.registerSubtype(Paint.TYPE, Paint.class);
        GameObjectDocument.REGISTRY.registerSubtype(Paint.TYPE, PaintDocument.class);
        gameObjectService.registerConfig(configModule.getPaintConfig());
        gameObjectService.registerFactory(new PaintFactory());

        GameObject.REGISTRY.registerSubtype(Paper.TYPE, Paper.class);
        GameObjectDocument.REGISTRY.registerSubtype(Paper.TYPE, PaperDocument.class);
        gameObjectService.registerConfig(configModule.getPaperConfig());
        gameObjectService.registerFactory(new PaperFactory());

        GameObject.REGISTRY.registerSubtype(WrappingPaper.TYPE, WrappingPaper.class);
        GameObjectDocument.REGISTRY.registerSubtype(WrappingPaper.TYPE, WrappingPaperDocument.class);
        gameObjectService.registerConfig(configModule.getWrappingPaperConfig());
        gameObjectService.registerFactory(new WrappingPaperFactory());

        this.wrappingPaperCraftService = new WrappingPaperCraftService(
                configModule.getWrappingPaperCraftConfig(),
                gameObjectService,
                newYearPlayerService,
                newYearStatService
        );

        this.wrappingPaperCraftMenu = new WrappingPaperCraftMenu(
                wrappingPaperCraftService,
                gameObjectService,
                messageService,
                configModule.getPaintConfig(),
                configModule.getPaperConfig()
        );

        this.wrappingPaperCraftButtonManager = new WrappingPaperCraftButtonManager(
                visualObjectService,
                worldService,
                wrappingPaperCraftMenu,
                configModule.getWrappingPaperCraftConfig()
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    wrappingPaperCraftService.tick();
                    wrappingPaperCraftMenu.refreshOpenedMenus();
                },
                20,
                20
        );

        GameObject.REGISTRY.registerSubtype(Toy.TYPE, Toy.class);
        GameObjectDocument.REGISTRY.registerSubtype(Toy.TYPE, ToyDocument.class);
        gameObjectService.registerConfig(configModule.getToyConfig());
        gameObjectService.registerFactory(new ToyFactory(configModule.getToyConfig()));

        this.toyMachineService = new ToyMachineService(
                worldService,
                configModule.getToyMachineConfig(),
                gameObjectService,
                newYearPlayerService,
                visualObjectService,
                messageService
        );
        toyMachineService.register();
        Bukkit.getScheduler().runTaskTimer(plugin, toyMachineService::tick, 20L, 20L);
        donateService.registerProcessor(new ToyMachineDonateProcessor(
                configModule.getToyMachineConfig(),
                toyMachineService,
                perkService
        ));

        GameObject.REGISTRY.registerSubtype(Flower.TYPE, Flower.class);
        GameObjectDocument.REGISTRY.registerSubtype(Flower.TYPE, FlowerDocument.class);
        gameObjectService.registerConfig(configModule.getFlowerConfig());
        gameObjectService.registerFactory(new FlowerFactory());

        GameObject.REGISTRY.registerSubtype(Tool.TYPE, Tool.class);
        GameObjectDocument.REGISTRY.registerSubtype(Tool.TYPE, ToolDocument.class);
        gameObjectService.registerConfig(configModule.getToolConfig());
        gameObjectService.registerFactory(new ToolFactory());

        this.toolService = new ToolService(
                configModule.getToolConfig(),
                gameObjectService,
                playerService,
                requirementService
        );

        this.toolUpgradeViewFactory = new ToolUpgradeViewFactory(
                toolService,
                requirementService
        );

        this.zoneToolService = new ZoneToolService();
        zoneToolService.register(configModule.getFlowerToolConfig());
        zoneToolService.register(configModule.getTreeToolConfig());

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                zoneToolService::tick,
                0,
                10
        );

        FlowerToolStatsService flowerToolStatsService = new FlowerToolStatsService(
                zoneToolService,
                toolService,
                newYearStatService,
                configModule.getFlowerToolConfig()
        );

        GameObject.REGISTRY.registerSubtype(Artifact.TYPE, Artifact.class);
        GameObjectDocument.REGISTRY.registerSubtype(Artifact.TYPE, ArtifactDocument.class);
        gameObjectService.registerConfig(configModule.getArtifactConfig());
        gameObjectService.registerFactory(new ArtifactFactory(
                configModule.getArtifactConfig(),
                statService,
                newYearStatService
        ));

        statService.registerEnrichingProvider(new EnrichingStatsProvider() {
            @Override
            public Collection<StatRangeSet> getStatRanges() {
                return configModule.getArtifactConfig().get().getRarityStats().values();
            }
        });

        configModule.getArtifactConfig().onReload(settings -> {
            settings.getRarityStats().values().forEach(statService::enrich);
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
                    NewYearPlayer player = bukkitPlayer.getBungeePlayer();
                    if (player == null) {
                        continue;
                    }
                    gameObjectService.normalize(player.getInventory().getItems(Artifact.class));
                    player.invalidateStatCache();
                }
            });
        });
        this.artifactService = new ArtifactService(
                configModule.getArtifactConfig(),
                gameObjectService,
                newYearPlayerService,
                newYearStatService,
                toolService,
                zoneToolService,
                messageService
        );

        this.flowerService = new FlowerService(
                worldService,
                configModule.getFlowerConfig(),
                gameObjectService,
                newYearPlayerService,
                visualObjectService,
                flowerToolStatsService,
                snowflakeService,
                newYearStatService,
                soundService,
                messageService,
                artifactService
        );

        this.toolUpgradeMenu = new ToolUpgradeMenu(
                toolService,
                toolUpgradeViewFactory,
                messageService,
                flowerService::refreshFlowerVisuals
        );

        zoneToolService.addToolChangeListener(flowerService::refreshFlowerVisuals);

        donateService.registerProcessor(new ToolDonateProcessor(
                gameObjectService,
                toolService,
                zoneToolService
        ));

        FlowerBloomService flowerBloomService = new FlowerBloomService(
                messageService,
                flowerToolStatsService,
                configModule.getFlowerConfig()
        );

        this.flowerAttackService = new FlowerAttackService(
                flowerToolStatsService,
                messageService,
                (player, flower) -> {
                    FlowerBloomService.CollectionBonus bonus = flowerBloomService.getBonus(player, flower);

                    flowerService.collectFlower(
                            player,
                            flower,
                            bonus.quantityMultiplier(),
                            bonus.snowflakeMultiplier(),
                            bonus.blooming()
                    );

                    if (!flower.isSpawned()) {
                        flowerBloomService.onCollected(player, flower);
                    }
                });

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                flowerBloomService::tick,
                1L,
                5L
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                flowerAttackService::tick,
                0,
                1
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                flowerService::tickRespawns,
                0,
                20
        );

        this.treeToolStatsService = new TreeToolStatsService(
                zoneToolService,
                toolService,
                newYearStatService
        );

        this.treeSnowflakeContributionService = new TreeSnowflakeContributionService(
                snowflakeService,
                treeToolStatsService
        );

        this.treeStructureFactory = new TreeStructureFactory();

        this.treePlacementService = new TreePlacementService(
                worldService,
                treeStructureFactory,
                configModule.getTreeConfig()
        );

        this.treeService = new TreeService(
                treePlacementService,
                treeToolStatsService
        );

        this.treeHitService = new TreeHitService(
                treeService,
                gameObjectService,
                newYearPlayerService,
                configModule.getTreeConfig(),
                treeSnowflakeContributionService,
                newYearStatService,
                messageService,
                artifactService
        );

        TreeTargetService treeTargetService = new TreeTargetService(treeService);

        this.treeAttackService = new TreeAttackService(
                treeTargetService,
                treeHitService,
                treeToolStatsService,
                messageService,
                soundService,
                new TreeWeakSpotService(configModule.getTreeConfig(), messageService, treeTargetService)
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                treeAttackService::tick,
                0,
                1
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                treeService::tickRespawns,
                0,
                20
        );

        ElfTargetService elfTargetService = new ElfTargetService(
                configModule.getElfConfig(),
                configModule.getTreeConfig(),
                worldService,
                flowerService,
                treeService
        );

        elfTargetService.validatePoints();

        this.recyclerService = new RecyclerService(
                configModule.getRecyclerConfig(),
                gameObjectService,
                newYearPlayerService,
                visualObjectService,
                newYearStatService
        );
        donateService.registerProcessor(new RecyclerSpeedDonateProcessor(perkService, recyclerService));
        donateService.registerProcessor(new RecyclerOfflineDonateProcessor(perkService));

        this.elfWorkforceService = new ElfWorkforceService(
                configModule.getElfConfig(),
                configModule.getTreeConfig(),
                worldService,
                elfStatsService,
                gameObjectService,
                flowerService,
                newYearStatService
        );

        this.elfVisualService = new ElfVisualService(
                configModule.getElfConfig(),
                elfTargetService,
                elfWorkforceService
        );

        this.elfSimulationService = new ElfSimulationService(
                configModule.getElfConfig(),
                configModule.getTreeConfig(),
                elfWorkforceService,
                elfStatsService,
                gameObjectService,
                recyclerService,
                flowerService,
                elfVisualService
        );
        donateService.registerProcessor(new ElfOfflineWorkDonateProcessor(
                configModule.getElfConfig(),
                perkService,
                elfSimulationService
        ));

        this.elfManagementService = new ElfManagementService(
                configModule.getElfConfig(),
                elfWorkforceService,
                elfSimulationService
        );

        this.elfMenuViewService = new ElfMenuViewService(
                configModule.getElfConfig(),
                worldService,
                elfWorkforceService,
                elfSimulationService,
                elfStatsService
        );

        this.elfMenuUpdateService = new ElfMenuUpdateService(
                elfMenuViewService,
                messageService,
                objectMapper
        );
        donateService.registerProcessor(new ExtraElfSlotDonateProcessor(perkService, elfMenuUpdateService));
        donateService.registerProcessor(new ElfEnergyDonateProcessor(
                configModule.getElfConfig(),
                perkService,
                elfSimulationService,
                elfMenuUpdateService
        ));

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                elfMenuUpdateService::tick,
                20L,
                20L
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                recyclerService::tick,
                20,
                20
        );

        long elfTickPeriod = Math.max(1, configModule.getElfConfig().get().getTickInterval().toMillis() / 50);

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                elfSimulationService::tick,
                elfTickPeriod,
                elfTickPeriod
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                elfVisualService::tick,
                1L,
                1L
        );

        new RecyclerStations(
                worldService,
                visualObjectService,
                gameObjectService,
                recyclerService,
                configModule.getRecyclerConfig()
        ).register();

        GameObject.REGISTRY.registerSubtype(Gift.TYPE, Gift.class);
        GameObjectDocument.REGISTRY.registerSubtype(Gift.TYPE, GiftDocument.class);
        gameObjectService.registerConfig(configModule.getGiftConfig());
        this.giftFactory = new GiftFactory(configModule.getGiftConfig());
        gameObjectService.registerFactory(giftFactory);

        this.giftCraftService = new GiftCraftService(
                configModule.getGiftConfig(),
                gameObjectService,
                newYearPlayerService,
                giftStorageService,
                giftFactory
        );

        this.giftCraftMenu = new GiftCraftMenu(
                giftCraftService,
                giftStorageService,
                messageService,
                configModule.getGiftCraftConfig()
        );

        this.giftCraftButtonManager = new GiftCraftButtonManager(
                visualObjectService,
                worldService,
                giftCraftMenu,
                configModule.getGiftCraftConfig()
        );

        this.santaService = new SantaService(
                worldService,
                newYearPlayerService,
                configModule.getSantaEventConfig()
        );

        this.santaVisualService = new SantaVisualService(
                santaService,
                visualObjectService
        );

        this.santaDropService = new SantaDropService(
                santaService,
                santaVisualService,
                rewardService,
                gameObjectService,
                messageService
        );

        this.santaBagMenuService = new SantaBagMenuService(
                santaService,
                santaVisualService,
                messageService
        );

        santaVisualService.tick();

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                santaService::tick,
                1L,
                1L
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                santaVisualService::tick,
                5L,
                5L
        );

        this.fortuneWheelService = new FortuneWheelService(
                configModule.getFortuneWheelConfig(),
                rewardService,
                gameObjectService,
                messageService
        );

        hudService.<NewYearPlayer>registerDataProvider(
                "money",
                player -> player.requireResource("money").getValue()
        );

        String snowflakeResource = configModule.getSnowflakesConfig().get().getResourceName();
        hudService.<NewYearPlayer>registerDataProvider(
                snowflakeResource,
                player -> player.requireResource(snowflakeResource).getValue()
        );

        hudService.<NewYearPlayer>registerDataProvider(
                "rebirth",
                player -> player.getRebirth()
        );

        hudService.<NewYearPlayer>registerDataProvider(
                StatisticsKey.PLAYTIME,
                player -> TimeUtils.formatDuration(
                        TimeUnit.MILLISECONDS,
                        player.getStatistic(StatisticsKey.PLAYTIME).toLong()
                )
        );

        hudService.registerDataProvider(
                "top",
                player -> "???"
        );

        rebirthService.setRebornHandler(
                new NewYearRebornHandler(
                        configModule.getRebirthConfig(),
                        newYearPlayerService,
                        toolService,
                        zoneToolService,
                        treeAttackService,
                        flowerAttackService,
                        flowerService,
                        giftCraftService,
                        giftDeliveryService,
                        giftStorageService,
                        elfSimulationService,
                        elfVisualService,
                        recyclerService
                )
        );

        glossaryService.registerDetailsProvider(
                new ToyGlossaryDetailsProvider(gameObjectService, worldService)
        );

        glossaryService.addCategory(GlossaryCategory.PET);
        glossaryService.addCategory(GlossaryCategory.AURA);
        glossaryService.addCategory(new GlossaryCategory(Toy.TYPE, "Игрушки", ToyDefinition.class));
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();

        messageService.registerListener(
                new PlayerSettingsUpdatePayloadListener<>(
                        settingsService,
                        NewYearPlayerSettings.class
                )
        );

        messageService.registerListener(
                new ToyGlossaryItemsPayloadListener(
                        glossaryMenu,
                        messageService,
                        configModule.getToyConfig(),
                        configModule.getGiftConfig()
                )
        );

        messageService.registerListener(new PatronPayloadListener(patronService));

        messageService.registerListener(new CatPayloadListener(catService));

        messageService.registerListener(new SelectDeliveryGiftPayloadListener(giftSelectionService));

        messageService.registerListener(new GiftThrowInputPayloadListener(giftThrowService));

        messageService.registerListener(new OrdersMenuRequestListener(ordersMenuService));

        messageService.registerListener(new OpenSantaBagRequestListener(santaBagMenuService));

        messageService.registerListener(new ContributeSantaBagRequestListener(santaBagMenuService));

        messageService.registerListener(new FlowerAttackPayloadListener(flowerService, flowerAttackService));

        messageService.registerListener(new RequestLoadResourcesListener(inventoryMenu));

        messageService.registerListener(new RequestLoadGiftsListener(inventoryMenu));
        messageService.registerListener(new DeleteGiftsListener((NewYearPlayerService) playerService));

        messageService.registerListener(new RequestLoadToysListener(inventoryMenu));
        messageService.registerListener(new RequestLoadArtifactsListener(inventoryMenu, artifactService));
        messageService.registerListener(new RequestSortingStatsArtifactsListener(
                configModule.getArtifactConfig(),
                messageService
        ));
        messageService.registerListener(new ArtifactSelectableItemUpdateListener(artifactService, messageService));
        messageService.registerListener(new DeleteArtifactsListener((NewYearPlayerService) playerService));
        messageService.registerListener(new DeleteToysListener((NewYearPlayerService) playerService));

        messageService.registerListener(new GiftStorageUsePayloadListener(giftStorageStationService));

        messageService.registerListener(new TreeAttackPayloadListener(treeAttackService));

        messageService.registerListener(new ToyMachineUsePayloadListener(toyMachineService));
        messageService.registerListener(toyMachineService);

        messageService.registerListener(new ClickWrappingPaperCraftButtonPayloadListener(wrappingPaperCraftButtonManager));

        messageService.registerListener(new ClickGiftCraftButtonPayloadListener(giftCraftButtonManager));

        messageService.registerListener(new GiftUpgradePayloadListener(giftUpgradeService));

        messageService.registerListener(fortuneWheelService);

        messageService.registerListener(new ElfMenuActionPayloadListener(elfManagementService, elfMenuUpdateService));

        messageService.registerListener(new PickupSantaDropRequestListener(santaDropService));

        messageService.registerListener(
                OpenElfEntityMenuPayload.CHANNEL,
                OpenElfEntityMenuPayload.class,
                (bukkitPlayer, payload) -> {
                    NewYearPlayer player = bukkitPlayer.getBungeePlayer();

                    if (player == null) {
                        return;
                    }

                    elfVisualService.findClickedElf(player, payload.getEntityId())
                            .ifPresent(worker -> elfMenuUpdateService.open(
                                            player,
                                            worker.worldId(),
                                            worker.section(),
                                            worker.slot().getIndex()
                                    )
                            );
                });
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();

        plugin.getServer().getPluginManager().registerEvents(soundService, plugin);

        plugin.getServer().getPluginManager().registerEvents(
                new MenuThemeListener(menuThemeSyncService),
                plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new PatronNpcListener(patronService),
                plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new PatronPlayerQuitListener(patronService),
                plugin
        );

        plugin.getServer().getPluginManager()
                .registerEvents(new CatPayloadListener(catService), plugin);

        plugin.getServer().getPluginManager().registerEvents(
                new PlayerFlexibleNpcInteractToolUpgradeListener(toolUpgradeMenu), plugin
        );
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();

        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);

        commanderService.registerCommand(new OrdersCommand(ordersMenuService));

        commanderService.registerCommand(new PatronAdminCommand(patronService));

        commanderService.registerCommand(new ResetDonateCommand(
                donateService,
                perkService,
                elfSimulationService,
                elfWorkforceService,
                elfMenuUpdateService,
                giftStorageStationService,
                toyMachineService,
                toolService,
                zoneToolService
        ));

        commanderService.registerCommand(new GiveRandomGiftCommand(gameObjectService, giftStorageService));
        commanderService.registerCommand(new GiveResourceCommand(gameObjectService, (NewYearPlayerService) playerService));
        commanderService.registerCommand(new GiveArtifactCommand(gameObjectService, (NewYearPlayerService) playerService));

        commanderService.registerCommand(new DayNightPhaseCommand(dayNightService));

        commanderService.registerCommand(new SetRebirthCommand());
        commanderService.registerCommand(new GiveRebirthPointsCommand());

        commanderService.registerCommand(new NyeSendCommand(IRealmService.get(), ITransferService.get()));
        commanderService.registerCommand(new NyeCdnCommand(ICdnCacheService.get()));
        if (IOnlineService.get() == null) {
            CoreApi.get().registerService(IOnlineService.class, new OnlineService(CoreApi.get().getSocketClient()));
        }
        commanderService.registerCommand(new NyeOnlineCommand(IOnlineService.get()));
        commanderService.registerCommand(new NyeStaffCommand(IOnlineService.get()));
    }

    @Override
    public void postInit() {
        super.postInit();

        playerInitializer.addKeyBindings(
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x31)
                        .description("Управление эльфами")
                        .onPlayerPressed((bukkitPlayer, _) -> {
                            NewYearPlayer player =
                                    bukkitPlayer.getBungeePlayer();

                            if (player == null) {
                                return;
                            }

                            elfMenuUpdateService.open(player);
        })
                        .build(),
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x25)
                        .description("Апгрейдер подарков")
                        .onPlayerPressed((bukkitPlayer, _) -> {
                            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

                            if (player == null) {
                                return;
                            }

                            giftUpgradeService.open(player);
        })
                        .build()
        );
    }
}

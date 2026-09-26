package dev.jhonnik.newyear;

import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightPhaseCommand;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.daynight.DayNightStateSender;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerFactory;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestPayloadListener;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestService;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestSpeedService;
import dev.jhonnik.newyear.flower.persistent.FlowerDocument;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.button.ClickGiftCraftButtonPayloadListener;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonManager;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenu;
import dev.jhonnik.newyear.gift.delivery.ChimneyMarkerService;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryArrowVisibilityPayload;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryInteractionService;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryService;
import dev.jhonnik.newyear.gift.inventory.DeleteGiftsListener;
import dev.jhonnik.newyear.gift.inventory.RequestLoadGiftsListener;
import dev.jhonnik.newyear.gift.storage.*;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paint.PaintFactory;
import dev.jhonnik.newyear.paint.persistent.PaintDocument;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.paper.PaperFactory;
import dev.jhonnik.newyear.paper.persistent.PaperDocument;
import dev.jhonnik.newyear.player.*;
import dev.jhonnik.newyear.player.inventory.RequestLoadResourcesListener;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerStations;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolFactory;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
import dev.jhonnik.newyear.tool.upgrade.PlayerFlexibleNpcInteractToolUpgradeListener;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeMenu;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeViewFactory;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyFactory;
import dev.jhonnik.newyear.toy.inventory.DeleteToysListener;
import dev.jhonnik.newyear.toy.inventory.RequestLoadToysListener;
import dev.jhonnik.newyear.toy.machine.ToyMachineService;
import dev.jhonnik.newyear.toy.machine.ToyMachineUsePayloadListener;
import dev.jhonnik.newyear.toy.persistent.ToyDocument;
import dev.jhonnik.newyear.tree.*;
import dev.jhonnik.newyear.tree.listener.TreeAttackPayloadListener;
import dev.jhonnik.newyear.tree.structure.TreePlacementService;
import dev.jhonnik.newyear.tree.structure.TreeStructureFactory;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.jhonnik.newyear.tree.wood.WoodFactory;
import dev.jhonnik.newyear.tree.wood.config.persistent.WoodDocument;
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
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.settings.listener.PlayerSettingsUpdateListener;
import dev.matswuuu.simulator.util.TimeUtils;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.IBukkitCommanderService;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

@Getter
public final class NewYearModule extends SimulatorModule<NewYearConfigModule> {

    private FlowerService flowerService;
    private FlowerHarvestService flowerHarvestService;
    private FlowerHarvestSpeedService flowerHarvestSpeedService;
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

    public NewYearModule(Plugin plugin,
                         ObjectMapper objectMapper,
                         NewYearConfigModule configModule) {
        super(plugin, objectMapper, configModule);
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
                boosterService,
                rebirthService,
                vipService,
                flowerService,
                flowerHarvestService,
                toolService,
                zoneToolService,
                treeService,
                treeAttackService,
                wrappingPaperCraftService,
                giftStorageService,
                giftCraftService
        );
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        NewYearPlayerService newYearPlayerService = (NewYearPlayerService) playerService;

        this.snowflakeService = new SnowflakeService(configModule.getSnowflakesConfig());

        this.dayNightService = new DayNightService(configModule.getDayNightConfig());
        dayNightService.addPhaseChangeListener(phase -> {
            String sound = phase == DayNightPhase.DAY ? "minecraft:nye.day_start" : "minecraft:nye.night_start";

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(
                        player.getLocation(),
                        sound,
                        1.0f,
                        1.0f
                );
            }
        });

        this.giftDeliveryService = new GiftDeliveryService(
                dayNightService,
                worldService,
                newYearPlayerService,
                configModule.getGiftDeliveryConfig()
        );

        this.chimneyMarkerService = new ChimneyMarkerService(
                giftDeliveryService,
                visualObjectService,
                configModule.getGiftDeliveryConfig()
        );

        new GiftDeliveryInteractionService(
                giftDeliveryService,
                chimneyMarkerService,
                messageService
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
                    dayNightService.tick();
                    dayNightStateSender.sendToAll();
                },
                20L,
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
                newYearPlayerService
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
                visualObjectService
        );
        toyMachineService.register();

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

        FlowerToolStatsService flowerToolStatsService = new FlowerToolStatsService(zoneToolService, toolService);

        this.flowerService = new FlowerService(
                worldService,
                configModule.getFlowerConfig(),
                gameObjectService,
                newYearPlayerService,
                visualObjectService,
                flowerToolStatsService,
                snowflakeService
        );

        this.toolUpgradeMenu = new ToolUpgradeMenu(
                toolService,
                toolUpgradeViewFactory,
                messageService,
                flowerService::refreshFlowerVisuals
        );

        zoneToolService.addToolChangeListener(flowerService::refreshFlowerVisuals);

        this.flowerHarvestSpeedService = new FlowerHarvestSpeedService();
        flowerHarvestSpeedService.registerProvider(flowerToolStatsService);

        this.flowerHarvestService = new FlowerHarvestService(
                flowerHarvestSpeedService,
                messageService,
                flowerService::completeHarvest
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                flowerHarvestService::tick,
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
                toolService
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
                treeSnowflakeContributionService
        );

        TreeTargetService treeTargetService = new TreeTargetService(treeService);

        this.treeAttackService = new TreeAttackService(
                treeTargetService,
                treeHitService,
                treeToolStatsService,
                messageService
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

        this.recyclerService = new RecyclerService(
                configModule.getRecyclerConfig(),
                gameObjectService,
                newYearPlayerService,
                visualObjectService
        );

        Bukkit.getScheduler().runTaskTimer(
                plugin,
                recyclerService::tick,
                20,
                20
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
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();

        messageService.registerListener(
                new PlayerSettingsUpdateListener<>(
                        settingsService,
                        NewYearPlayerSettings.class
                )
        );

        messageService.registerListener(new FlowerHarvestPayloadListener(flowerService, flowerHarvestService));

        messageService.registerListener(new RequestLoadResourcesListener(inventoryMenu));

        messageService.registerListener(new RequestLoadGiftsListener(inventoryMenu));
        messageService.registerListener(new DeleteGiftsListener((NewYearPlayerService) playerService));

        messageService.registerListener(new RequestLoadToysListener(inventoryMenu));
        messageService.registerListener(new DeleteToysListener((NewYearPlayerService) playerService));

        messageService.registerListener(new GiftStorageUsePayloadListener(giftStorageStationService));

        messageService.registerListener(new TreeAttackPayloadListener(treeAttackService));

        messageService.registerListener(new ToyMachineUsePayloadListener(toyMachineService));

        messageService.registerListener(new ClickWrappingPaperCraftButtonPayloadListener(wrappingPaperCraftButtonManager));

        messageService.registerListener(new ClickGiftCraftButtonPayloadListener(giftCraftButtonManager));

        messageService.registerListener(
                GiftDeliveryArrowVisibilityPayload.CHANNEL,
                GiftDeliveryArrowVisibilityPayload.class,
                (player, payload) ->
                        chimneyMarkerService.setArrowHidden(player, payload.isHidden())
        );
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();

        plugin.getServer().getPluginManager().registerEvents(
                new PlayerFlexibleNpcInteractToolUpgradeListener(toolUpgradeMenu), plugin
        );
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();

        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);

        commanderService.registerCommand(new GiveRandomGiftCommand(gameObjectService, giftStorageService));

        commanderService.registerCommand(new DayNightPhaseCommand(dayNightService));
    }
}

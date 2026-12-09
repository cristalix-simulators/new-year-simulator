package dev.jhonnik.newyear;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseRouletteItemService;
import dev.jhonnik.newyear.abuse.banner.AbuseBannerService;
import dev.jhonnik.newyear.event.arena.ArenaEventService;
import dev.jhonnik.newyear.abuse.listener.ClickAbuseBannerListener;
import dev.jhonnik.newyear.eventchest.EventChestService;
import dev.jhonnik.newyear.event.arena.listener.ArenaEventListener;
import dev.jhonnik.newyear.event.arena.listener.ArenaRegisterListener;
import dev.jhonnik.newyear.fortune.listener.FortuneWheelListener;
import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.abuse.AbuseCommand;
import dev.jhonnik.newyear.abuse.donate.AbuseDonateProcessor;
import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.abuse.persistent.AbuseRouletteItemDocument;
import dev.jhonnik.newyear.abuse.listener.UseAbuseRouletteItemListener;
import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.ArtifactFactory;
import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.artifact.inventory.ArtifactSelectableItemUpdateListener;
import dev.jhonnik.newyear.artifact.inventory.DeleteArtifactsListener;
import dev.jhonnik.newyear.artifact.inventory.RequestLoadArtifactsListener;
import dev.jhonnik.newyear.artifact.inventory.RequestSortingStatsArtifactsListener;
import dev.jhonnik.newyear.artifact.persistence.ArtifactDocument;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.booster.NewYearBoosterThxHandler;
import dev.jhonnik.newyear.cat.CatService;
import dev.jhonnik.newyear.cat.donate.CatDonateProcessor;
import dev.jhonnik.newyear.cat.listener.CatPayloadListener;
import dev.jhonnik.newyear.command.GiveArtifactCommand;
import dev.jhonnik.newyear.command.GiveResourceCommand;
import dev.jhonnik.newyear.command.NyeCdnCommand;
import dev.jhonnik.newyear.command.NyeEffectsCommand;
import dev.jhonnik.newyear.command.NyeHistoryCommand;
import dev.jhonnik.newyear.command.NyeOnlineCommand;
import dev.jhonnik.newyear.command.NyeSendCommand;
import dev.jhonnik.newyear.command.NyeStaffCommand;
import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightPhaseCommand;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.daynight.DayNightStateSender;
import dev.jhonnik.newyear.daynight.NightVignetteService;
import dev.jhonnik.newyear.daynight.listener.NightVignettePlayerListener;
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
import dev.jhonnik.newyear.flower.donate.FlowerLuckDonateProcessor;
import dev.jhonnik.newyear.flower.persistent.FlowerDocument;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.fortune.FortuneWheelService;
import dev.jhonnik.newyear.friend.FriendBoostService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.GiveRandomGiftCommand;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.button.ClickGiftCraftButtonPayloadListener;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonManager;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenu;
import dev.jhonnik.newyear.gift.delivery.*;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderCatalog;
import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersCommand;
import dev.jhonnik.newyear.gift.donate.GiftSackDonateProcessor;
import dev.jhonnik.newyear.gift.inventory.DeleteGiftsListener;
import dev.jhonnik.newyear.gift.inventory.RequestLoadGiftsListener;
import dev.jhonnik.newyear.gift.inventory.donate.GiftInventoryDonateProcessor;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.gift.sleigh.command.SleighCommand;
import dev.jhonnik.newyear.gift.sleigh.donate.FastOrderRefreshDonateProcessor;
import dev.jhonnik.newyear.gift.sleigh.donate.InfiniteFuelDonateProcessor;
import dev.jhonnik.newyear.gift.sleigh.listener.SleighPlayerListener;
import dev.jhonnik.newyear.gift.sleigh.listener.SleighVisibilitySettingsHandler;
import dev.jhonnik.newyear.gift.sleigh.listener.SleighRequestListener;
import dev.jhonnik.newyear.gift.sleigh.order.SleighOrderService;
import dev.jhonnik.newyear.gift.sleigh.station.SleighStationService;
import dev.jhonnik.newyear.gift.sleigh.upgrade.SleighUpgradeService;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.gift.upgrade.listener.GiftUpgradePayloadListener;
import dev.jhonnik.newyear.glossary.RebirthGlossaryDetailsProvider;
import dev.jhonnik.newyear.glossary.ToyGlossaryDetailsProvider;
import dev.jhonnik.newyear.glossary.listener.ToyGlossaryItemsPayloadListener;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.guide.GuideGiftStageHandler;
import dev.jhonnik.newyear.guide.GuideTrainingStageHandler;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirementHandler;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirementHandler;
import dev.jhonnik.newyear.guide.requirement.HaveGuideItemRequirementHandler;
import dev.jhonnik.newyear.guide.requirement.RollPatronRequirementHandler;
import dev.jhonnik.newyear.nature.donate.NatureRespawnDonateProcessor;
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
import dev.jhonnik.newyear.patron.listener.PatronPayloadListener;
import dev.jhonnik.newyear.player.*;
import dev.jhonnik.newyear.player.donate.InventoryExpansionDonateProcessor;
import dev.jhonnik.newyear.rebirth.GiveRebirthPointsCommand;
import dev.jhonnik.newyear.rebirth.NewYearRebornHandler;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerStations;
import dev.jhonnik.newyear.recycler.donate.RecyclerOfflineDonateProcessor;
import dev.jhonnik.newyear.recycler.donate.RecyclerSpeedDonateProcessor;
import dev.jhonnik.newyear.santa.SantaService;
import dev.jhonnik.newyear.santa.donate.EventGiftCollectorDonateProcessor;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuService;
import dev.jhonnik.newyear.santa.menu.listener.ContributeSantaBagRequestListener;
import dev.jhonnik.newyear.santa.menu.listener.OpenSantaBagRequestListener;
import dev.jhonnik.newyear.santa.roll.SantaDropService;
import dev.jhonnik.newyear.santa.roll.listener.PickupSantaDropRequestListener;
import dev.jhonnik.newyear.santa.visual.SantaVisualService;
import dev.jhonnik.newyear.snow.SnowMiningService;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolFactory;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.donate.ToolDonateProcessor;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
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
import dev.jhonnik.newyear.toy.machine.listener.ToyMachineMenuListener;
import dev.jhonnik.newyear.toy.persistent.ToyDocument;
import dev.jhonnik.newyear.tree.*;
import dev.jhonnik.newyear.tree.listener.TreeAttackPayloadListener;
import dev.jhonnik.newyear.tree.structure.TreePlacementService;
import dev.jhonnik.newyear.tree.structure.TreeStructureFactory;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.jhonnik.newyear.tree.wood.WoodFactory;
import dev.jhonnik.newyear.tree.wood.config.persistent.WoodDocument;
import dev.jhonnik.newyear.ui.NpcInteractListener;
import dev.jhonnik.newyear.ui.OpenFeatureMenuPayload;
import dev.jhonnik.newyear.ui.MenuThemeSyncService;
import dev.jhonnik.newyear.ui.listener.MenuThemeListener;
import dev.jhonnik.newyear.util.ModuleScheduler;
import dev.jhonnik.newyear.weather.FallingSnowService;
import dev.jhonnik.newyear.weather.listener.FallingSnowPlayerListener;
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
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.online.IOnlineService;
import ru.cristalix.core.online.OnlineService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class NewYearModule extends SimulatorModule<NewYearConfigModule> {

    private final FriendBoostService friendBoostService;
    private final AbuseClientService abuseService;
    private ArenaEventService arenaEventService;
    private NewYearOfflineSimulationService offlineSimulationService;
    private NewYearPlayerSession playerSession;
    private GuideGiftService guideGiftService;
    private GiftLockService giftLockService;
    private NewYearPlayerService newYearPlayerService;
    /**
     * Every task started by this module, all of them are cancelled in {@link #destroy()}.
     */
    private final ModuleScheduler scheduler;

    private MenuThemeSyncService menuThemeSyncService;
    private FallingSnowService fallingSnowService;

    private ArtifactService artifactService;
    private FlowerService flowerService;
    private FlowerAttackService flowerAttackService;
    private ToolService toolService;
    private ZoneToolService zoneToolService;
    private SnowMiningService snowMiningService;
    private ToolUpgradeMenu toolUpgradeMenu;
    private TreeService treeService;
    private TreeAttackService treeAttackService;
    private RecyclerService recyclerService;
    private ToyMachineService toyMachineService;
    private WrappingPaperCraftService wrappingPaperCraftService;
    private WrappingPaperCraftButtonManager wrappingPaperCraftButtonManager;
    private GiftCraftService giftCraftService;
    private GiftCraftButtonManager giftCraftButtonManager;
    private DayNightService dayNightService;
    private NightVignetteService nightVignetteService;
    private SnowflakeService snowflakeService;
    private ElfWorkforceService elfWorkforceService;
    private ElfStatsService elfStatsService;
    private ElfSimulationService elfSimulationService;
    private ElfManagementService elfManagementService;
    private ElfMenuUpdateService elfMenuUpdateService;
    private ElfVisualService elfVisualService;
    private NewYearStatService newYearStatService;
    private GiftUpgradeService giftUpgradeService;
    private SleighService sleighService;
    private AbuseBannerService abuseBannerService;
    private GuideTrainingStageHandler guideTrainingStageHandler;
    private BukkitTask elfSimulationTask;
    private ChimneyMarkerService chimneyMarkerService;
    private DayNightStateSender dayNightStateSender;
    private FlowerBloomService flowerBloomService;
    private SleighStationService sleighStationService;
    private SantaVisualService santaVisualService;
    private SantaBagMenuService santaBagMenuService;
    private SantaDropService santaDropService;
    private FortuneWheelService fortuneWheelService;
    private PatronService patronService;
    private CatService catService;

    public NewYearModule(
            Plugin plugin,
            ObjectMapper objectMapper,
            NewYearConfigModule configModule,
            FriendBoostService friendBoostService,
            AbuseClientService abuseService
    ) {
        super(plugin, objectMapper, configModule);
        this.scheduler = new ModuleScheduler(plugin);
        this.friendBoostService = friendBoostService;
        this.abuseService = abuseService;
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
                rankService,
                flowerService,
                toolService,
                treeService,
                snowMiningService,
                wrappingPaperCraftService,
                offlineSimulationService,
                elfVisualService,
                patronService,
                playerSession,
                artifactService,
                dayNightStateSender
        );
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        registerInfrastructure();
        registerStatsAndAbuse();
        registerPatron();
        registerCat();
        registerSnowflakesAndDayNight();
        registerSleigh();
        registerPaperCrafting();
        registerToys();
        registerNature();
        registerElvesAndRecycler();
        registerCraftingAndSanta();
        registerHudAndRebirth();
    }

    /**
     * Weather, the guide and requirement handlers, the menu theme.
     */
    private void registerInfrastructure() {
        this.fallingSnowService = new FallingSnowService();
        settingsService.registerUpdateHandler(fallingSnowService);
        scheduler.repeat(fallingSnowService::tick, 20L, 20L);

        CoreApi coreApi = CoreApi.get();

        if (coreApi.getService(ICdnCacheService.class) == null) {
            coreApi.registerService(ICdnCacheService.class, new CdnCacheService(coreApi.getSocketClient()));
        }

        this.petService = new NewYearPetService(playerService, configModule.getPetConfig());

        this.guideGiftService = new GuideGiftService(guideService, configModule.getGiftDeliveryConfig());
        this.giftLockService = new GiftLockService(guideGiftService);

        guideService.registerStageHandler(new GuideGiftStageHandler(guideGiftService));

        requirementService.registerHandler(new HaveGuideItemRequirementHandler());
        requirementService.registerHandler(new DeliverGuideGiftRequirementHandler(guideGiftService));
        requirementService.registerHandler(new RollPatronRequirementHandler());
        requirementService.registerHandler(new GuideActionRequirementHandler());

        this.menuThemeSyncService = new MenuThemeSyncService(configModule.getMenuThemeConfig(), messageService);
        configModule.getMenuThemeConfig().onReload(ignored ->
                scheduler.run(menuThemeSyncService::sendToAll)
        );
    }

    /**
     * Stats, the abuses with their arena events and the simple perk donates.
     */
    private void registerStatsAndAbuse() {
        this.newYearPlayerService = (NewYearPlayerService) playerService;
        this.newYearStatService = new NewYearStatService(boosterService, friendBoostService, abuseService);
        abuseService.setMessageService(messageService);
        AbuseRouletteItemService rouletteItems = new AbuseRouletteItemService(
                configModule.getAbuseConfig(), newYearPlayerService);
        this.arenaEventService = new ArenaEventService(
                configModule.getArenaConfigs(),
                rewardService,
                abuseService,
                CoreApi.get().getSocketClient(),
                rouletteItems
        );
        scheduler.repeat(arenaEventService::tick, 20L, 20L);
        GameObject.REGISTRY.registerSubtype(AbuseRouletteItem.TYPE, AbuseRouletteItem.class);
        GameObjectDocument.REGISTRY.registerSubtype(AbuseRouletteItem.TYPE, AbuseRouletteItemDocument.class);
        donateService.registerProcessor(new AbuseDonateProcessor(configModule.getAbuseConfig(), rouletteItems));
        messageService.registerListener(new UseAbuseRouletteItemListener(abuseService, newYearPlayerService, messageService,
                rouletteItems, menuService, CoreApi.get().getSocketClient()));
        this.abuseBannerService = new AbuseBannerService(
                configModule.getAbuseBannerConfig(),
                configModule.getAbuseConfig(),
                abuseService,
                visualObjectService,
                worldService,
                donateService
        );
        messageService.registerListener(new ClickAbuseBannerListener(abuseBannerService));
        boosterService.setBoosterThxHandler(new NewYearBoosterThxHandler());
        donateService.registerProcessor(new FlowerLuckDonateProcessor(perkService));
        donateService.registerProcessor(new NatureRespawnDonateProcessor(perkService));
    }

    /**
     * Patrons.
     */
    private void registerPatron() {
        this.patronService = new PatronService(
                configModule.getPatronConfig(),
                messageService,
                statService,
                guideService
        );

        donateService.registerProcessor(new PatronKeyDonateProcessor(patronService));
        donateService.registerProcessor(new PatronSlotDonateProcessor(patronService));
        newYearPlayerService.registerResourceReceiver(configModule.getPatronConfig().get().getFragmentResource(),
                (player, fragments) -> patronService.grantFragments(player, fragments.getValue().toLong()));
        new EventChestService(configModule.getEventChestConfig(), newYearPlayerService).register();

        configModule.getPatronConfig().onReload(ignored ->
                scheduler.run(patronService::reload)
        );

        scheduler.repeat(patronService::tick, 20L, 10L);
    }

    /**
     * The cat.
     */
    private void registerCat() {
        catService = new CatService(configModule.getCatConfig(), playerService, messageService, donateService);

        donateService.registerProcessor(new CatDonateProcessor(catService));

        configModule.getCatConfig().onReload(ignored ->
                scheduler.run(catService::reload)
        );
    }

    /**
     * Gift upgrade, snowflakes and the day and night cycle.
     */
    private void registerSnowflakesAndDayNight() {
        this.giftUpgradeService = new GiftUpgradeService(newYearPlayerService, messageService, awakeningService,
                gameObjectService, giftLockService);

        this.elfStatsService = new ElfStatsService(configModule.getToolConfig());

        this.snowflakeService = new SnowflakeService(configModule.getSnowflakesConfig(), newYearStatService);

        this.dayNightService = new DayNightService(configModule.getDayNightConfig());
        dayNightService.addPhaseChangeListener(phase -> {
            String sound = phase == DayNightPhase.DAY ? NewYearSound.DAY_START : NewYearSound.NIGHT_START;

            for (Player player : Bukkit.getOnlinePlayers()) {
                Wada.get().getSoundPlayer().play(Sound.builder()
                        .url(sound)
                        .location(player.getLocation())
                        .volume(1.0f)
                        .pitch(1.0f)
                        .category(SoundCategory.MASTER)
                        .build(), player);
            }
        });
    }

    /**
     * Gift delivery, the sleigh and its orders, the night effects and the world time.
     */
    private void registerSleigh() {
        GiftDeliveryService giftDeliveryService = new GiftDeliveryService(
                worldService,
                newYearPlayerService,
                configModule.getGiftDeliveryConfig(),
                newYearStatService,
                guideGiftService,
                playerId -> scheduler.run(() -> catService.sendDeliveredGifts(playerId))
        );

        GiftOrderCatalog sleighOrderCatalog = new GiftOrderCatalog(
                worldService,
                gameObjectService,
                configModule.getToyConfig(),
                configModule.getToyMachineConfig(),
                configModule.getGiftConfig(),
                configModule.getGiftCraftConfig(),
                configModule.getWrappingPaperCraftConfig()
        );
        SleighOrderService sleighOrderService = new SleighOrderService(
                configModule.getGiftDeliveryConfig(), sleighOrderCatalog, newYearStatService
        );
        sleighStationService = new SleighStationService(
                configModule.getGiftDeliveryConfig(), worldService, visualObjectService
        );
        this.sleighService = new SleighService(
                configModule.getGiftDeliveryConfig(),
                dayNightService,
                giftDeliveryService,
                sleighOrderService,
                newYearPlayerService,
                worldService,
                messageService,
                plugin,
                sleighStationService,
                menuService,
                guideGiftService,
                guideService,
                newYearStatService,
                giftLockService,
                new SleighUpgradeService(configModule.getGiftDeliveryConfig(), sleighOrderService)
        );
        scheduler.repeat(sleighService::tick, 1L, 1L);

        this.chimneyMarkerService = new ChimneyMarkerService(
                configModule.getGiftDeliveryConfig(), sleighService::getCurrentTarget
        );
        scheduler.repeat(chimneyMarkerService::tick, 20L, 20L);

        this.nightVignetteService = new NightVignetteService();
        this.dayNightStateSender = new DayNightStateSender(
                dayNightService,
                configModule.getDayNightConfig(),
                messageService,
                nightVignetteService
        );
        // The time stands still, so it is set once, when the worlds are there.
        scheduler.run(() -> {
            for (var simulatorWorld : worldService.getWorlds()) {
                var world = simulatorWorld.getMap().getWorld();
                world.setGameRuleValue("doDaylightCycle", "false");
                world.setTime(6000L);
            }
        });
        scheduler.repeat(dayNightStateSender::tick, 1L, 20L);

        donateService.registerProcessor(new InventoryExpansionDonateProcessor(perkService));
        donateService.registerProcessor(new GiftInventoryDonateProcessor(perkService));
        donateService.registerProcessor(new InfiniteFuelDonateProcessor(perkService, sleighService));
        donateService.registerProcessor(new FastOrderRefreshDonateProcessor(perkService, sleighService));
    }

    /**
     * Wood, paint, paper and the wrapping paper crafting.
     */
    private void registerPaperCrafting() {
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

        WrappingPaperCraftMenu wrappingPaperCraftMenu = new WrappingPaperCraftMenu(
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

        scheduler.repeat(() -> {
                    wrappingPaperCraftService.tick();
                    wrappingPaperCraftMenu.refreshOpenedMenus();
                },
                20,
                20
        );
    }

    /**
     * Toys and the toy machine.
     */
    private void registerToys() {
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
        scheduler.repeat(toyMachineService::tick, 20L, 20L);
        donateService.registerProcessor(new ToyMachineDonateProcessor(
                configModule.getToyMachineConfig(),
                toyMachineService,
                perkService
        ));
    }

    /**
     * Flowers, tools, artifacts, trees and the snow mining.
     */
    private void registerNature() {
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

        ToolUpgradeViewFactory toolUpgradeViewFactory = new ToolUpgradeViewFactory(
                toolService,
                requirementService
        );

        this.zoneToolService = new ZoneToolService();
        zoneToolService.register(configModule.getFlowerToolConfig());
        zoneToolService.register(configModule.getTreeToolConfig());
        zoneToolService.register(configModule.getSnowMiningConfig());

        scheduler.repeat(zoneToolService::tick, 0, 10);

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

        configModule.getArtifactConfig().onReload(settings ->
            scheduler.run(() -> {
                settings.getRarityStats().values().forEach(statService::enrich);
                for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
                    NewYearPlayer player = bukkitPlayer.getBungeePlayer();
                    if (player == null) {
                        continue;
                    }
                    gameObjectService.normalize(player.getInventory().getItems(Artifact.class));
                    player.invalidateStatCache();
                }
            })
        );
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

        this.flowerBloomService = new FlowerBloomService(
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

        scheduler.repeat(flowerBloomService::tick, 1L, 5L);

        scheduler.repeat(flowerAttackService::tick, 0, 1);

        scheduler.repeat(flowerService::tickRespawns, 0, 20);

        TreeToolStatsService treeToolStatsService = new TreeToolStatsService(
                zoneToolService,
                toolService,
                newYearStatService
        );

        TreeSnowflakeContributionService treeSnowflakeContributionService = new TreeSnowflakeContributionService(
                snowflakeService,
                treeToolStatsService
        );

        TreeStructureFactory treeStructureFactory = new TreeStructureFactory();

        TreePlacementService treePlacementService = new TreePlacementService(
                worldService,
                treeStructureFactory,
                configModule.getTreeConfig()
        );

        this.treeService = new TreeService(
                treePlacementService,
                treeToolStatsService,
                treeSnowflakeContributionService
        );

        TreeHitService treeHitService = new TreeHitService(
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
                messageService
        );

        scheduler.repeat(treeAttackService::tick, 0, 1);

        this.snowMiningService = new SnowMiningService(
                worldService,
                configModule.getSnowMiningConfig(),
                zoneToolService,
                newYearStatService,
                gameObjectService,
                messageService,
                snowflakeService,
                fakeMiningService,
                treeAttackService,
                artifactService,
                guideService
        );
        configModule.getSnowMiningConfig().onReload(ignored ->
                scheduler.run(snowMiningService::reload)
        );
        scheduler.repeat(snowMiningService::tick, 0, 1);

        scheduler.repeat(treeService::tickRespawns, 0, 20);
    }

    /**
     * Elves, the recycler and the gifts they work with.
     */
    private void registerElvesAndRecycler() {
        ElfTargetService elfTargetService = new ElfTargetService(
                configModule.getElfConfig(),
                configModule.getTreeConfig(),
                worldService,
                flowerService,
                treeService
        );

        elfTargetService.validatePoints();

        this.recyclerService = new RecyclerService(
                scheduler,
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

        GameObject.REGISTRY.registerSubtype(Gift.TYPE, Gift.class);
        GameObjectDocument.REGISTRY.registerSubtype(Gift.TYPE, GiftDocument.class);
        gameObjectService.registerConfig(configModule.getGiftConfig());
        GiftFactory giftFactory = new GiftFactory(configModule.getGiftConfig());
        gameObjectService.registerFactory(giftFactory);
        donateService.registerProcessor(new GiftSackDonateProcessor(worldService, gameObjectService, giftFactory));

        this.giftCraftService = new GiftCraftService(
                configModule.getGiftConfig(),
                gameObjectService,
                newYearPlayerService,
                giftFactory
        );

        this.elfSimulationService = new ElfSimulationService(
                configModule.getElfConfig(),
                configModule.getTreeConfig(),
                elfWorkforceService,
                elfStatsService,
                gameObjectService,
                recyclerService,
                flowerService,
                elfVisualService,
                giftCraftService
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

        ElfMenuViewService elfMenuViewService = new ElfMenuViewService(
                configModule.getElfConfig(),
                worldService,
                elfWorkforceService,
                elfSimulationService,
                elfStatsService
        );

        this.elfMenuUpdateService = new ElfMenuUpdateService(elfMenuViewService, messageService);
        donateService.registerProcessor(new ExtraElfSlotDonateProcessor(perkService, elfMenuUpdateService));
        donateService.registerProcessor(new ElfEnergyDonateProcessor(
                configModule.getElfConfig(),
                perkService,
                elfSimulationService,
                elfMenuUpdateService
        ));

        scheduler.repeat(elfMenuUpdateService::tick, 20L, 20L);

        scheduler.repeat(recyclerService::tick, 20L, 20L);

        scheduleElfSimulation();
        configModule.getElfConfig().onReload(ignored ->
                scheduler.run(this::scheduleElfSimulation)
        );

        scheduler.repeat(elfVisualService::tick, 1L, 1L);

        new RecyclerStations(
                worldService,
                visualObjectService,
                gameObjectService,
                recyclerService,
                configModule.getRecyclerConfig()
        ).register();
    }

    /**
     * The guide training, gift crafting, Santa and the fortune wheel.
     */
    private void registerCraftingAndSanta() {
        this.guideTrainingStageHandler = new GuideTrainingStageHandler(
                guideService, questService, flowerService, patronService, newYearPlayerService, gameObjectService,
                configModule.getLootBoxConfig(),
                configModule.getAwakeningConfig(), configModule.getToyMachineConfig(), messageService,
                sleighStationService, sleighService, guideGiftService
        );
        guideService.registerStageHandler(guideTrainingStageHandler);

        GiftCraftMenu giftCraftMenu = new GiftCraftMenu(
                giftCraftService,
                messageService,
                configModule.getGiftCraftConfig(),
                menuService
        );

        this.giftCraftButtonManager = new GiftCraftButtonManager(
                visualObjectService,
                worldService,
                giftCraftMenu,
                configModule.getGiftCraftConfig()
        );

        SantaService santaService = new SantaService(
                worldService,
                newYearPlayerService,
                configModule.getSantaEventConfig(),
                giftLockService
        );

        configModule.getSantaEventConfig().onReload(ignored ->
                scheduler.run(santaService::reload)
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
                messageService,
                newYearPlayerService
        );

        this.santaBagMenuService = new SantaBagMenuService(
                santaService,
                santaVisualService,
                messageService,
                giftLockService
        );

        santaVisualService.tick();
        donateService.registerProcessor(new EventGiftCollectorDonateProcessor(perkService));
        scheduler.repeat(santaDropService::collectAutomatically, 20L, 20L);

        scheduler.repeat(santaService::tick, 1L, 1L);

        scheduler.repeat(santaVisualService::tick, 5L, 5L);

        this.fortuneWheelService = new FortuneWheelService(
                configModule.getFortuneWheelConfig(),
                rewardService,
                gameObjectService,
                messageService
        );
    }

    /**
     * Hud data, the rebirth and the glossary.
     */
    private void registerHudAndRebirth() {
        hudService.<NewYearPlayer>registerDataProvider(
                NewYearResource.MONEY,
                player -> player.requireResource(NewYearResource.MONEY).getValue()
        );

        hudService.<NewYearPlayer>registerDataProvider(
                NewYearResource.SNOWFLAKES,
                player -> player.requireResource(NewYearResource.SNOWFLAKES).getValue()
        );

        hudService.<NewYearPlayer>registerDataProvider(
                "rebirth",
                NewYearPlayer::getRebirth
        );

        hudService.<NewYearPlayer>registerDataProvider(
                StatisticsKey.PLAYTIME,
                player -> TimeUtils.formatDuration(
                        TimeUnit.MILLISECONDS,
                        player.getStatistic(StatisticsKey.PLAYTIME).toLong()
                )
        );

        // The place in the money top. Only the first entries of a board are ranked, a player below them sees the limit.
        hudService.registerDataProvider(
                "top",
                player -> leaderboardService.getLeaderboard("lb-money1")
                        .map(leaderboard -> {
                            long rank = leaderboard.getPlayerRank(player.getId());
                            return rank < 0 ? leaderboard.getEntriesLimit() + "+" : "#" + rank;
                        })
                        .orElse("#?")
        );

        this.offlineSimulationService = new NewYearOfflineSimulationService(elfSimulationService, recyclerService);
        this.playerSession = new NewYearPlayerSession(
                elfVisualService,
                offlineSimulationService,
                giftCraftService,
                treeAttackService,
                snowMiningService,
                treeService,
                zoneToolService,
                flowerAttackService,
                flowerService,
                giftUpgradeService,
                sleighService,
                chimneyMarkerService,
                recyclerService,
                elfMenuUpdateService,
                flowerBloomService,
                fortuneWheelService,
                santaDropService,
                patronService,
                catService,
                nightVignetteService,
                fallingSnowService
        );

        rebirthService.setRebornHandler(
                new NewYearRebornHandler(
                        configModule.getRebirthConfig(),
                        configModule.getEventChestConfig(),
                        newYearPlayerService,
                        toolService,
                        flowerService,
                        elfSimulationService,
                        elfVisualService,
                        recyclerService,
                        sleighService,
                        playerSession
                )
        );

        glossaryService.registerDetailsProvider(
                new ToyGlossaryDetailsProvider(gameObjectService, worldService)
        );
        glossaryService.registerDetailsProvider(
                new RebirthGlossaryDetailsProvider(configModule.getRebirthConfig().get(), worldService)
        );

        glossaryService.addCategory(GlossaryCategory.PET);
        glossaryService.addCategory(GlossaryCategory.AURA);
        glossaryService.addCategory(new GlossaryCategory(Toy.TYPE, NewYearI18n.COMMON_TOYS, ToyDefinition.class));
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();

        messageService.registerListener(new ArenaRegisterListener(arenaEventService));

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

        messageService.registerListener(new SleighRequestListener(sleighService));

        messageService.registerListener(new OpenSantaBagRequestListener(santaBagMenuService));

        messageService.registerListener(new ContributeSantaBagRequestListener(santaBagMenuService));

        messageService.registerListener(new FlowerAttackPayloadListener(flowerService, flowerAttackService));

        messageService.registerListener(new RequestLoadGiftsListener(inventoryMenu, messageService, giftLockService));
        messageService.registerListener(new DeleteGiftsListener(newYearPlayerService, giftLockService));

        messageService.registerListener(new RequestLoadToysListener(inventoryMenu));
        messageService.registerListener(new RequestLoadArtifactsListener(inventoryMenu, artifactService));
        messageService.registerListener(new RequestSortingStatsArtifactsListener(
                configModule.getArtifactConfig(),
                messageService
        ));
        messageService.registerListener(new ArtifactSelectableItemUpdateListener(artifactService, messageService));
        messageService.registerListener(new DeleteArtifactsListener(newYearPlayerService));
        messageService.registerListener(new DeleteToysListener(newYearPlayerService));

        messageService.registerListener(new TreeAttackPayloadListener(treeAttackService));

        messageService.registerListener(new ToyMachineUsePayloadListener(toyMachineService));
        messageService.registerListener(new ToyMachineMenuListener(toyMachineService));

        messageService.registerListener(new ClickWrappingPaperCraftButtonPayloadListener(wrappingPaperCraftButtonManager));

        messageService.registerListener(new ClickGiftCraftButtonPayloadListener(giftCraftButtonManager));

        messageService.registerListener(new GiftUpgradePayloadListener(giftUpgradeService));

        messageService.registerListener(new FortuneWheelListener(fortuneWheelService));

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

        plugin.getServer().getPluginManager().registerEvents(snowMiningService, plugin);
        plugin.getServer().getPluginManager().registerEvents(new ArenaEventListener(arenaEventService), plugin);

        plugin.getServer().getPluginManager().registerEvents(new SleighPlayerListener(sleighService), plugin);
        settingsService.registerUpdateHandler(new SleighVisibilitySettingsHandler(sleighService, scheduler));

        plugin.getServer().getPluginManager().registerEvents(
                new NightVignettePlayerListener(dayNightService, nightVignetteService), plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new FallingSnowPlayerListener(fallingSnowService), plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new MenuThemeListener(menuThemeSyncService),
                plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new NpcInteractListener()
                        .register(NpcInteractListener.FORTUNE_WHEEL, (player, value) -> messageService.send(
                                player.getPlayer(), OpenFeatureMenuPayload.CHANNEL, new OpenFeatureMenuPayload("fortune-wheel")
                        ))
                        .register(NpcInteractListener.CATS, (player, value) -> messageService.send(
                                player.getPlayer(), OpenFeatureMenuPayload.CHANNEL, new OpenFeatureMenuPayload("cats")
                        ))
                        .register(NpcInteractListener.PATRON, (player, value) -> patronService.open(player))
                        .register(NpcInteractListener.GIFT_UPGRADE, (player, value) -> giftUpgradeService.open(player))
                        .register(NpcInteractListener.TOOL_UPGRADE, toolUpgradeMenu::openSelected),
                plugin
        );
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();

        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);

        AbuseCommand abuseCommand = new AbuseCommand(abuseService, configModule.getAbuseConfig());
        configModule.getAbuseConfig().onReload(ignored ->
                scheduler.run(abuseCommand::applyPermissions)
        );
        commanderService.registerCommand(abuseCommand);
        commanderService.registerCommand(new OrdersCommand(sleighService));
        commanderService.registerCommand(new SleighCommand(sleighService));

        commanderService.registerCommand(new PatronAdminCommand(patronService));

        commanderService.registerCommand(new ResetDonateCommand(
                donateService,
                perkService,
                elfSimulationService,
                elfWorkforceService,
                elfMenuUpdateService,
                toyMachineService,
                toolService,
                zoneToolService
        ));

        commanderService.registerCommand(new GiveRandomGiftCommand(gameObjectService, newYearPlayerService));
        commanderService.registerCommand(new GiveResourceCommand(gameObjectService, newYearPlayerService));
        commanderService.registerCommand(new GiveArtifactCommand(gameObjectService, newYearPlayerService));

        commanderService.registerCommand(new DayNightPhaseCommand(dayNightService));
        commanderService.registerCommand(new NyeEffectsCommand(dayNightService));

        commanderService.registerCommand(new GiveRebirthPointsCommand());

        commanderService.registerCommand(new NyeSendCommand(IRealmService.get(), ITransferService.get()));
        commanderService.registerCommand(new NyeCdnCommand(ICdnCacheService.get()));
        if (IOnlineService.get() == null) {
            CoreApi.get().registerService(IOnlineService.class, new OnlineService(CoreApi.get().getSocketClient()));
        }
        commanderService.registerCommand(new NyeOnlineCommand(IOnlineService.get()));
        commanderService.registerCommand(new NyeHistoryCommand(IOnlineService.get()));
        commanderService.registerCommand(new NyeStaffCommand(IOnlineService.get()));
    }

    @Override
    public void postInit() {
        super.postInit();

        KeyBinding ordersKeyBinding = KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x25) // K
                        .description(NewYearI18n.SLEIGH_DELIVERY_ORDERS)
                        .onPlayerPressed((bukkitPlayer, _) -> {
                            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
                            if (player != null) {
                                sleighService.openOrders(player);
                            }
                        })
                        .build();

        playerInitializer.addKeyBindings(
                ordersKeyBinding,
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x31) // N
                        .description(NewYearI18n.COMMON_ELF_MANAGEMENT)
                        .onPlayerPressed((bukkitPlayer, _) -> {
                            NewYearPlayer player =
                                    bukkitPlayer.getBungeePlayer();

                            if (player == null) {
                                return;
                            }

                            elfMenuUpdateService.open(player);
                        })
                        .build()
        );
    }

    /**
     * (Re)starts the elf simulation with the configured interval.
     */
    private void scheduleElfSimulation() {
        scheduler.cancel(elfSimulationTask);
        long period = Math.max(1, configModule.getElfConfig().get().getTickInterval().toMillis() / 50);
        elfSimulationTask = scheduler.repeat(elfSimulationService::tick, period, period);
    }

    @Override
    public void destroy() {
        if (arenaEventService != null) {
            arenaEventService.shutdown();
        }
        scheduler.cancelAll();
        if (snowMiningService != null) {
            snowMiningService.clear();
        }
        if (recyclerService != null) {
            recyclerService.shutdown();
        }
        if (sleighService != null) {
            sleighService.shutdown();
        }
        if (sleighStationService != null) {
            sleighStationService.clear();
        }
        if (nightVignetteService != null) {
            nightVignetteService.destroy();
        }
        if (fallingSnowService != null) {
            fallingSnowService.shutdown();
        }
        if (elfVisualService != null) {
            elfVisualService.shutdown();
        }
        if (santaVisualService != null) {
            santaVisualService.shutdown();
        }
        if (toyMachineService != null) {
            toyMachineService.destroy();
        }
        if (chimneyMarkerService != null) {
            chimneyMarkerService.clear();
        }
        if (guideTrainingStageHandler != null) {
            guideTrainingStageHandler.shutdown();
        }
        if (giftCraftButtonManager != null) {
            giftCraftButtonManager.shutdown();
        }
        if (wrappingPaperCraftButtonManager != null) {
            wrappingPaperCraftButtonManager.shutdown();
        }
        if (abuseBannerService != null) {
            abuseBannerService.shutdown();
        }
        super.destroy();
    }
}

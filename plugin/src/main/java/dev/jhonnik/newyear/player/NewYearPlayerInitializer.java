package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestService;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.storage.GiftStorageService;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.jhonnik.newyear.tree.TreeService;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.rebirth.RebirthService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class NewYearPlayerInitializer extends SimulatorPlayerInitializer<NewYearPlayer> {

    public static final String BIND_CATEGORY = "New Year Simulator";

    private final FlowerService flowerService;
    private final FlowerHarvestService flowerHarvestService;
    private final ZoneToolService zoneToolService;
    private final ToolService toolService;
    private final TreeService treeService;
    private final TreeAttackService treeAttackService;
    private final WrappingPaperCraftService wrappingPaperCraftService;
    private final GiftStorageService giftStorageService;
    private final GiftCraftService giftCraftService;

    public NewYearPlayerInitializer(
            SimulatorWorldService worldService,
            SimulatorPlayerService<?> playerService,
            ResourcePackService resourcePackService,
            StatService statService,
            GameObjectService gameObjectService,
            AuraService auraService,
            PetService petService,
            PerkService perkService,
            EventService eventService,
            PlayerSettingsService settingsService,
            NotificationService notificationService,
            VisualObjectService visualObjectService,
            ConfigSupplier<GameResourceConfig> resourceConfig,
            GuideService guideService,
            BattlePassService battlePassService,
            BoosterService boosterService,
            RebirthService rebirthService,
            VipService vipService,
            FlowerService flowerService,
            FlowerHarvestService flowerHarvestService,
            ToolService toolService,
            ZoneToolService zoneToolService,
            TreeService treeService,
            TreeAttackService treeAttackService,
            WrappingPaperCraftService wrappingPaperCraftService,
            GiftStorageService giftStorageService,
            GiftCraftService giftCraftService
    ) {
        super(
                BIND_CATEGORY,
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
                resourceConfig,
                guideService,
                battlePassService,
                boosterService,
                rebirthService,
                vipService
        );

        this.flowerService = flowerService;
        this.flowerHarvestService = flowerHarvestService;
        this.toolService = toolService;
        this.zoneToolService = zoneToolService;
        this.treeService = treeService;
        this.treeAttackService = treeAttackService;
        this.wrappingPaperCraftService = wrappingPaperCraftService;
        this.giftStorageService = giftStorageService;
        this.giftCraftService = giftCraftService;
    }

    @Override
    public void initializeData(NewYearPlayer simulatorPlayer) {
        super.initializeData(simulatorPlayer);

        giftStorageService.initialize(simulatorPlayer);
        toolService.initialize(simulatorPlayer);
        treeService.initializePlayer(simulatorPlayer);
        wrappingPaperCraftService.process(simulatorPlayer, System.currentTimeMillis());
    }

    @Override
    public void initializePlayer(NewYearPlayer simulatorPlayer) {
        super.initializePlayer(simulatorPlayer);

        flowerService.initializeFlowers(simulatorPlayer);
    }

    @Override
    public void initializeMods(NewYearPlayer simulatorPlayer) {
        super.initializeMods(simulatorPlayer);
    }

    @Override
    public void destroy(NewYearPlayer simulatorPlayer) {
        giftCraftService.cancel(simulatorPlayer);
        treeAttackService.destroy(simulatorPlayer.getId());
        zoneToolService.destroy(simulatorPlayer);
        flowerHarvestService.destroy(simulatorPlayer);
        flowerService.destroy(simulatorPlayer);

        super.destroy(simulatorPlayer);
    }
}

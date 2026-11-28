package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.elf.ElfVisualService;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.attack.FlowerAttackService;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.sleigh.donate.InfiniteFuelDonateProcessor;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.snow.SnowMiningService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.jhonnik.newyear.tree.TreeService;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.notification.GameNotificationService;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.rank.RankService;
import dev.matswuuu.simulator.rebirth.RebirthService;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class NewYearPlayerInitializer extends SimulatorPlayerInitializer<NewYearPlayer> {

    public static final String BIND_CATEGORY = "New Year Simulator";

    private final ArtifactService artifactService;
    private final FlowerService flowerService;
    private final FlowerAttackService flowerAttackService;
    private final ZoneToolService zoneToolService;
    private final ToolService toolService;
    private final TreeService treeService;
    private final TreeAttackService treeAttackService;
    private final SnowMiningService snowMiningService;
    private final WrappingPaperCraftService wrappingPaperCraftService;
    private final GiftCraftService giftCraftService;
    private final NewYearOfflineSimulationService offlineSimulationService;
    private final ElfVisualService elfVisualService;
    private final GiftUpgradeService giftUpgradeService;
    private final PatronService patronService;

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
            GameNotificationService notificationService,
            VisualObjectService visualObjectService,
            ConfigSupplier<GameResourceConfig> resourceConfig,
            GuideService guideService,
            BattlePassService battlePassService,
            QuestService questService,
            BoosterService boosterService,
            RebirthService rebirthService,
            TalentService talentService,
            VipService vipService,
            ChatService chatService,
            LeaderboardService leaderboardService,
            RankService rankService,
            FlowerService flowerService,
            FlowerAttackService flowerAttackService,
            ToolService toolService,
            ZoneToolService zoneToolService,
            TreeService treeService,
            TreeAttackService treeAttackService,
            SnowMiningService snowMiningService,
            WrappingPaperCraftService wrappingPaperCraftService,
            GiftCraftService giftCraftService,
            NewYearOfflineSimulationService offlineSimulationService,
            ElfVisualService elfVisualService,
            GiftUpgradeService giftUpgradeService,
            PatronService patronService,
            ArtifactService artifactService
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
                questService,
                boosterService,
                rebirthService,
                talentService,
                vipService,
                chatService,
                leaderboardService,
                rankService
        );

        this.artifactService = artifactService;
        this.flowerService = flowerService;
        this.flowerAttackService = flowerAttackService;
        this.toolService = toolService;
        this.zoneToolService = zoneToolService;
        this.treeService = treeService;
        this.treeAttackService = treeAttackService;
        this.snowMiningService = snowMiningService;
        this.wrappingPaperCraftService = wrappingPaperCraftService;
        this.giftCraftService = giftCraftService;
        this.offlineSimulationService = offlineSimulationService;
        this.elfVisualService = elfVisualService;
        this.giftUpgradeService = giftUpgradeService;
        this.patronService = patronService;
    }

    private void registerRebirthStats(NewYearPlayer player) {
        player.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();

            for (int level = 1; level <= player.getRebirth(); level++) {
                rebirthService.getRebirthLevel(level).ifPresent(properties -> {
                    properties.getRewards().stream()
                            .filter(StatReward.class::isInstance)
                            .map(StatReward.class::cast)
                            .map(StatReward::getStat)
                            .map(Stat::copy)
                            .forEach(stats::add);
                });
            }

            return stats;
        });

        player.invalidateStatCache();
    }

    @Override
    public void initializeData(NewYearPlayer simulatorPlayer) {
        InfiniteFuelDonateProcessor.migratePurchase(simulatorPlayer);
        super.initializeData(simulatorPlayer);
        artifactService.initialize(simulatorPlayer);

        registerRebirthStats(simulatorPlayer);

        patronService.initialize(simulatorPlayer);
        offlineSimulationService.initialize(simulatorPlayer);
        toolService.initialize(simulatorPlayer);
        treeService.initializePlayer(simulatorPlayer);
        long blockCount = simulatorPlayer.getWorldDataMap().values().stream()
                .flatMap(world -> world.getChunks().values().stream())
                .mapToLong(chunk -> chunk.getBlocks().size())
                .sum();

        log.info(
                "Initialized tree blocks. playerId={}, treeCount={}, customBlockCount={}",
                simulatorPlayer.getId(),
                treeService.getTrees(simulatorPlayer).size(),
                blockCount
        );
        snowMiningService.initializePlayer(simulatorPlayer);
        wrappingPaperCraftService.process(simulatorPlayer, System.currentTimeMillis());
    }

    @Override
    public void initializePlayer(NewYearPlayer simulatorPlayer) {
        super.initializePlayer(simulatorPlayer);

        flowerService.initializeFlowers(simulatorPlayer);
        elfVisualService.enable(simulatorPlayer);
    }

    @Override
    public void initializeMods(NewYearPlayer player) {
        super.initializeMods(player);
        sendOfflineReport(player, player.getPendingElfOfflineReport());
        player.setPendingElfOfflineReport(null);

        sendOfflineReport(player, player.getPendingRecyclerOfflineReport());
        player.setPendingRecyclerOfflineReport(null);
    }

    private void sendOfflineReport(NewYearPlayer player, String report) {
        if (report == null) {
            return;
        }

        NotificationService.send(
                player,
                new Notification()
                        .setMessage(report)
                        .setDuration(12)
                        .setMaxWidth(320)
                        .setStoreInHistory(true)
                        .setCombineSimilar(false)
        );
    }

    @Override
    public void destroy(NewYearPlayer simulatorPlayer) {
        elfVisualService.disable(simulatorPlayer);
        offlineSimulationService.destroy(simulatorPlayer);

        giftCraftService.cancel(simulatorPlayer);
        treeAttackService.destroy(simulatorPlayer.getId());
        snowMiningService.destroy(simulatorPlayer);
        treeService.destroy(simulatorPlayer);
        zoneToolService.destroy(simulatorPlayer);
        flowerAttackService.destroy(simulatorPlayer);
        flowerService.destroy(simulatorPlayer);
        giftUpgradeService.destroy(simulatorPlayer.getId());

        super.destroy(simulatorPlayer);
    }
}

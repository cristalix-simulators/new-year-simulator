package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.guide.requirement.HaveGuideItemRequirement;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.gift.sleigh.station.SleighStationService;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.guide.requirement.RollPatronRequirement;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideStageHandler;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.tutorial.ShowTutorialHintPayload;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GuideTrainingStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final GuideService guide;
    private final QuestService quests;
    private final FlowerService flowers;
    private final PatronService patrons;
    private final NewYearPlayerService players;
    private final GameObjectService objects;
    private final ConfigSupplier<LootBoxConfig> lootBoxes;
    private final ConfigSupplier<AwakeningConfig> awakening;
    private final ConfigSupplier<ToyMachineConfig> toyMachines;
    private final MessageService messages;
    private final SleighStationService sleighStations;
    private final SleighService sleighService;
    private final GuideGiftService guideGifts;
    private final Map<UUID, ShownTarget> shown = new HashMap<>();

    public GuideTrainingStageHandler(
            GuideService guide,
            QuestService quests,
            FlowerService flowers,
            PatronService patrons,
            NewYearPlayerService players,
            GameObjectService objects,
            ConfigSupplier<LootBoxConfig> lootBoxes,
            ConfigSupplier<AwakeningConfig> awakening,
            ConfigSupplier<ToyMachineConfig> toyMachines,
            MessageService messages,
            SleighStationService sleighStations,
            SleighService sleighService,
            GuideGiftService guideGifts
    ) {
        this.guide = guide;
        this.quests = quests;
        this.flowers = flowers;
        this.patrons = patrons;
        this.players = players;
        this.objects = objects;
        this.lootBoxes = lootBoxes;
        this.awakening = awakening;
        this.toyMachines = toyMachines;
        this.messages = messages;
        this.sleighStations = sleighStations;
        this.sleighService = sleighService;
        this.guideGifts = guideGifts;
    }

    @Override
    public void onRequirementStarted(SimulatorPlayer player, GuideStage stage, GuideRequirement requirement) {
        hide(player);
        update((NewYearPlayer) player, requirement.getRequirement());
    }

    @Override
    public void onStageUpdated(SimulatorPlayer player, GuideStage stage) {
        guide.getCurrentRequirement(player).ifPresent(requirement ->
                update((NewYearPlayer) player, requirement.getRequirement()));
    }

    private void update(NewYearPlayer player, Requirement requirement) {
        if (!player.isModsLoaded()) return;
        if (requirement instanceof DeliverGuideGiftRequirement delivery) {
            showSleigh(player, delivery);
        } else if (requirement instanceof HaveGuideItemRequirement item) {
            if (flowers.isConfiguredFlower(item.getItemName())) {
                showFlower(player, item.getItemName());
            }
        } else if (requirement instanceof GuideActionRequirement action
                && GuideActionRequirement.TOY_MACHINE_USES.equals(action.getStatistic())) {
            grantOnce(player, "toy-machine-money", () ->
                    player.addResource(NewYearResource.MONEY, toyMachines.get().getToyPrices().get(1)));
        } else if (requirement instanceof RollPatronRequirement) {
            patrons.ensureGuideKey(player);
        } else if (requirement instanceof OpenLootBoxRequirement lootBox) {
            var definition = lootBoxes.get().getLootBoxes().stream()
                    .filter(box -> lootBox.matchesLootBox(box.getId())).findFirst().orElseThrow();
            grantOnce(player, "pet-case-money", () ->
                    player.addResource(definition.getCurrency(), definition.getPrice().get(1)));
        } else if (requirement instanceof AwakeObjectRequirement) {
            int price = awakening.get().getMachines().stream()
                    .filter(machine -> "starter-awakening".equals(machine.getId()))
                    .findFirst().orElseThrow().getRezonitPrice();
            grantOnce(player, "awakening-crystal", () -> player.addResource("rezonit", price));
            String grant = "nye-guide-aid:awakening-protection";
            if (!player.getStatistic(grant).greaterThan(BigNumber.ZERO)) {
                AwakeningProtectionCatalyst catalyst = objects.create(awakening.get().getProtectionCatalyst().getName());
                catalyst.setQuantity(new BigNumber(1));
                var inventory = player.getInventory();
                if (!inventory.isLimitReached(inventory.getSection(catalyst), catalyst)
                        && players.addItem(player, catalyst)) {
                    player.incrementStatistic(grant, new BigNumber(1));
                }
            }
        } else if (requirement instanceof CompleteQuestRequirement quest
                && "nye-complete-first-quest".equals(quest.getId())) {
            boolean completed = player.getQuestStore().getQuests().values().stream()
                    .filter(data -> quests.getQuestBranchByQuestId(data.getId())
                            .filter(branch -> branch.getId().equals(quest.getBranchId())).isPresent())
                    .anyMatch(data -> quests.isCompleted(player, data));
            if (completed) {
                player.getGuideState().addProgress(quest.getId(), new BigNumber(1));
            }
        }
    }

    private void showSleigh(NewYearPlayer player, DeliverGuideGiftRequirement requirement) {
        var config = requirement.getSleighHint();
        String worldId = guideGifts.getTarget().getWorldId();
        if (config == null || sleighService.isFlying(player.getId()) || player.getCurrentWorld() == null
                || !worldId.equals(player.getCurrentWorld().getId())) {
            hide(player);
            return;
        }
        Location location = sleighStations.find(player);
        if (location == null || !location.getWorld().equals(player.getPlayer().getWorld())) {
            hide(player);
            return;
        }
        String key = "sleigh:" + worldId + ":" + location;
        if (isShown(player, key)) return;
        WorldHintData hint = new WorldHintData();
        hint.setHandlerId(config.getHandlerId());
        hint.setText(config.getText());
        hint.setSize(config.getSize());
        hint.setOrigin(config.getOrigin());
        hint.setAlign(config.getAlign());
        hint.setRotation(config.getRotation());
        hint.setShowPathArrow(config.isShowPathArrow());
        hint.setShowMarker(config.isShowMarker());
        hint.setShowWaypointArrow(config.isShowWaypointArrow());
        showBox(player, key, location, hint, null);
    }

    private void grantOnce(NewYearPlayer player, String key, Runnable action) {
        String id = "nye-guide-aid:" + key;
        if (player.getStatistic(id).greaterThan(BigNumber.ZERO)) return;
        action.run();
        player.incrementStatistic(id, new BigNumber(1));
    }

    private void showFlower(NewYearPlayer player, String name) {
        ShownTarget previous = shown.get(player.getId());
        SpawnedFlower flower = previous == null ? null : previous.flower();
        if (flower == null || !flower.isSpawned() || !name.equals(flower.getDefinition().getName())
                || !flower.getPoint().worldId().equals(player.getPlayer().getWorld().getUID())) {
            flower = flowers.ensureGuideFlower(player, name).orElse(null);
        }
        if (flower == null) {
            hide(player);
            return;
        }
        double[] size = flower.getDefinition().getModelDisplay().getSize();
        if (size == null || size.length != 3) size = new double[]{1, 1.6, 1};
        double width = Math.hypot(size[0], size[2]) + 0.1;
        Location location = flower.getVisualObject().getLocation();
        String key = "flower:" + flower.getVisualObject().getId() + ":" + location;
        if (isShown(player, key)) return;
        WorldHintData hint = new WorldHintData();
        hint.setHandlerId("location");
        hint.setText("");
        hint.setSize(new double[]{width, size[1] + 0.1, width});
        hint.setShowPathArrow(true);
        showBox(player, key, location, hint, flower);
    }

    private void showBox(NewYearPlayer player, String key, Location location, WorldHintData hint, SpawnedFlower flower) {
        hide(player);
        hint.setType(WorldHintData.TYPE);
        hint.setPos(MessageUtils.toArray(location));
        messages.send(player.getPlayer(), ShowTutorialHintPayload.SHOW,
                new ShowTutorialHintPayload(List.of(hint)));
        shown.put(player.getId(), new ShownTarget(key, hint, flower));
    }

    private boolean isShown(NewYearPlayer player, String key) {
        ShownTarget target = shown.get(player.getId());
        return target != null && target.key().equals(key);
    }

    private void hide(SimulatorPlayer player) {
        ShownTarget target = shown.remove(player.getId());
        if (target == null) return;
        if (target.box() != null) messages.send(player.getPlayer(), ShowTutorialHintPayload.REMOVE,
                new ShowTutorialHintPayload(List.of(target.box())));
    }

    /**
     * Removes the hints that are still shown.
     */
    public void shutdown() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null) {
                hide(player);
            }
        }
        shown.clear();
    }

    @Override
    public void onRequirementFinished(SimulatorPlayer player, GuideStage stage, GuideRequirement requirement) {
        hide(player);
    }

    @Override
    public void onStageFinished(SimulatorPlayer player, GuideStage stage) {
        hide(player);
    }

    @Override
    public void onPlayerQuit(SimulatorPlayer player) {
        shown.remove(player.getId());
    }

    private record ShownTarget(String key, WorldHintData box, SpawnedFlower flower) {
    }
}

package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.guide.requirement.HaveGuideItemRequirement;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.guide.requirement.RollPatronRequirement;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.recycler.config.RecyclerConfig;
import dev.jhonnik.newyear.recycler.config.RecyclerStationConfig;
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
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.requirement.handler.world.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.tutorial.ShowTutorialHintPayload;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.hint.data.EntityHint;
import gg.cristalix.wada.component.patharrow.data.PathArrow;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GuideTrainingStageHandler implements GuideStageHandler<SimulatorPlayer> {
    private static final Color NPC_HINT_COLOR = new Color("#ed1fa7");

    private final GuideService guide;
    private final QuestService quests;
    private final FlowerService flowers;
    private final PatronService patrons;
    private final NewYearPlayerService players;
    private final GameObjectService objects;
    private final SimulatorWorldService worlds;
    private final ConfigSupplier<RecyclerConfig> recyclers;
    private final ConfigSupplier<LootBoxConfig> lootBoxes;
    private final ConfigSupplier<AwakeningConfig> awakening;
    private final ConfigSupplier<ToyMachineConfig> toyMachines;
    private final MessageService messages;
    private final Map<UUID, ShownTarget> shown = new HashMap<>();

    public GuideTrainingStageHandler(
            GuideService guide,
            QuestService quests,
            FlowerService flowers,
            PatronService patrons,
            NewYearPlayerService players,
            GameObjectService objects,
            SimulatorWorldService worlds,
            ConfigSupplier<RecyclerConfig> recyclers,
            ConfigSupplier<LootBoxConfig> lootBoxes,
            ConfigSupplier<AwakeningConfig> awakening,
            ConfigSupplier<ToyMachineConfig> toyMachines,
            MessageService messages
    ) {
        this.guide = guide;
        this.quests = quests;
        this.flowers = flowers;
        this.patrons = patrons;
        this.players = players;
        this.objects = objects;
        this.worlds = worlds;
        this.recyclers = recyclers;
        this.lootBoxes = lootBoxes;
        this.awakening = awakening;
        this.toyMachines = toyMachines;
        this.messages = messages;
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
        if (requirement instanceof TalkWithNpcRequirement talk) {
            showNpc(player, TalkWithNpcRequirementHandler.getNpc(talk.getNpcKey()));
        } else if (requirement instanceof HaveGuideItemRequirement item) {
            if (flowers.isConfiguredFlower(item.getItemName())) {
                showFlower(player, item.getItemName());
            } else if (recyclers.get().getPaintByRarity().containsValue(item.getItemName())) {
                showRecycler(player, recyclers.get().getFlowers());
            } else if (recyclers.get().getPaperName().equals(item.getItemName())) {
                showRecycler(player, recyclers.get().getWood());
            }
        } else if (requirement instanceof GuideActionRequirement action
                && GuideActionRequirement.TOY_MACHINE_USES.equals(action.getStatistic())) {
            grantOnce(player, "toy-machine-money", () ->
                    player.addResource("money", toyMachines.get().getToyPrices().get(1)));
        } else if (requirement instanceof RollPatronRequirement) {
            grantOnce(player, "patron-key", () -> patrons.grantKeys(player, 1));
            showNpcByMetadata(player, "patron-menu");
        } else if (requirement instanceof OpenLootBoxRequirement lootBox) {
            var definition = lootBoxes.get().getLootBoxes().stream()
                    .filter(box -> lootBox.matchesLootBox(box.getId())).findFirst().orElseThrow();
            grantOnce(player, "pet-case-money", () ->
                    player.addResource(definition.getCurrency(), definition.getPrice().get(1)));
            if (player.getCurrentWorld() != null) {
                String point = definition.getLocation();
                var map = player.getCurrentWorld().getMap();
                if (!map.getPoints(point).isEmpty()) {
                    showBox(player, "lootbox:" + point,
                            map.requirePoint(point).getAdjustedLocation(), new double[]{1.5, 2, 1.5}, null);
                } else {
                    hide(player);
                }
            } else {
                hide(player);
            }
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
            showNpcByMetadata(player, "awakening-machine");
        } else if (requirement instanceof CompleteQuestRequirement quest
                && "nye-complete-first-quest".equals(quest.getId())) {
            boolean completed = player.getQuestStore().getQuests().values().stream()
                    .filter(data -> quests.getQuestBranchByQuestId(data.getId())
                            .filter(branch -> branch.getId().equals(quest.getBranchId())).isPresent())
                    .anyMatch(data -> quests.isCompleted(player, data));
            if (completed) {
                player.getGuideState().addProgress(quest.getId(), new BigNumber(1));
            } else {
                showNpcByMetadata(player, "questMenu");
            }
        }
    }

    private void grantOnce(NewYearPlayer player, String key, Runnable action) {
        String id = "nye-guide-aid:" + key;
        if (player.getStatistic(id).greaterThan(BigNumber.ZERO)) return;
        action.run();
        player.incrementStatistic(id, new BigNumber(1));
    }

    private void showNpcByMetadata(NewYearPlayer player, String metadata) {
        Wada.get().getFlexibleNPCManager().getNpcById().values().stream()
                .filter(npc -> npc.hasMetadata(metadata))
                .filter(npc -> npc.getLocation().getWorld() == player.getPlayer().getWorld())
                .findFirst().ifPresentOrElse(npc -> showNpc(player, npc), () -> hide(player));
    }

    private void showNpc(NewYearPlayer player, FlexibleNPC npc) {
        Location location = npc.getLocation();
        if (location.getWorld() != player.getPlayer().getWorld()) {
            hide(player);
            return;
        }
        String key = "npc:" + npc.getKey() + ":" + location;
        if (isShown(player, key)) return;
        hide(player);
        EntityHint hint = EntityHint.builder().npc(npc).color(NPC_HINT_COLOR).xray(true).build();
        PathArrow arrow = PathArrow.builder().endLocation(location).color(NPC_HINT_COLOR).build();
        Wada.get().getHintManager().show(hint, player.getPlayer());
        Wada.get().getPathArrowManager().show(arrow, player.getPlayer());
        shown.put(player.getId(), new ShownTarget(key, null, null, hint, arrow));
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
        showBox(player, "flower:" + flower.getVisualObject().getId(),
                flower.getVisualObject().getLocation(), new double[]{width, size[1] + 0.1, width}, flower);
    }

    private void showRecycler(NewYearPlayer player, List<RecyclerStationConfig> stations) {
        for (RecyclerStationConfig station : stations) {
            Location location = worlds.requireLocation(station.getPlatePoint());
            if (location.getWorld() != player.getPlayer().getWorld()) continue;
            double[] size = station.getPlateSize();
            showBox(player, "recycler:" + station.getPlatePoint(), location,
                    new double[]{size[0], station.getPlateHitboxHeight(), size[2]}, null);
            return;
        }
        hide(player);
    }

    private void showBox(NewYearPlayer player, String target, Location location,
                         double[] size, SpawnedFlower flower) {
        String key = target + ":" + location;
        if (isShown(player, key)) return;
        hide(player);
        WorldHintData hint = new WorldHintData();
        hint.setType(WorldHintData.TYPE);
        hint.setHandlerId("location");
        hint.setText("");
        hint.setPos(MessageUtils.toArray(location));
        hint.setSize(size.clone());
        hint.setShowPathArrow(true);
        messages.send(player.getPlayer(), ShowTutorialHintPayload.SHOW,
                new ShowTutorialHintPayload(List.of(hint)));
        shown.put(player.getId(), new ShownTarget(key, hint, flower, null, null));
    }

    private boolean isShown(NewYearPlayer player, String key) {
        ShownTarget target = shown.get(player.getId());
        return target != null && target.key().equals(key);
    }

    private void hide(SimulatorPlayer player) {
        ShownTarget target = shown.remove(player.getId());
        if (target == null) return;
        if (target.npc() != null) Wada.get().getHintManager().remove(target.npc().getId(), player.getPlayer());
        if (target.arrow() != null) Wada.get().getPathArrowManager().remove(target.arrow(), player.getPlayer());
        if (target.box() != null) messages.send(player.getPlayer(), ShowTutorialHintPayload.REMOVE,
                new ShowTutorialHintPayload(List.of(target.box())));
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

    private record ShownTarget(String key, WorldHintData box, SpawnedFlower flower,
                               EntityHint npc, PathArrow arrow) {
    }
}

package dev.jhonnik.newyear.rebirth;

import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.elf.ElfVisualService;
import dev.jhonnik.newyear.elf.ElfWorkforceState;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryService;
import dev.jhonnik.newyear.gift.storage.GiftStorageService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerState;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftState;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rebirth.RebornHandler;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;

import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Consumer;

public class NewYearRebornHandler extends RebornHandler<NewYearPlayer> {

    private final NewYearPlayerService playerService;
    private final ToolService toolService;
    private final ZoneToolService zoneToolService;
    private final TreeAttackService treeAttackService;
    private final FlowerHarvestService flowerHarvestService;
    private final FlowerService flowerService;
    private final GiftCraftService giftCraftService;
    private final GiftDeliveryService giftDeliveryService;
    private final GiftStorageService giftStorageService;
    private final ElfSimulationService elfSimulationService;
    private final ElfVisualService elfVisualService;
    private final RecyclerService recyclerService;

    public NewYearRebornHandler(
            ConfigSupplier<RebirthConfig> rebirthConfig,
            NewYearPlayerService playerService,
            ToolService toolService,
            ZoneToolService zoneToolService,
            TreeAttackService treeAttackService,
            FlowerHarvestService flowerHarvestService,
            FlowerService flowerService,
            GiftCraftService giftCraftService,
            GiftDeliveryService giftDeliveryService,
            GiftStorageService giftStorageService,
            ElfSimulationService elfSimulationService,
            ElfVisualService elfVisualService,
            RecyclerService recyclerService
    ) {
        super(rebirthConfig);

        this.playerService = playerService;
        this.toolService = toolService;
        this.zoneToolService = zoneToolService;
        this.treeAttackService = treeAttackService;
        this.flowerHarvestService = flowerHarvestService;
        this.flowerService = flowerService;
        this.giftCraftService = giftCraftService;
        this.giftDeliveryService = giftDeliveryService;
        this.giftStorageService = giftStorageService;
        this.elfSimulationService = elfSimulationService;
        this.elfVisualService = elfVisualService;
        this.recyclerService = recyclerService;
    }

    @Override
    public void onReborn(NewYearPlayer player, RebirthLevelProperties level) {
        stopActions(player);
        clearProduction(player);
        restoreInitialState(player);

        super.onReborn(player, level);

        player.invalidateStatCache();
    }

    private void stopActions(NewYearPlayer player) {
        elfVisualService.disable(player);
        treeAttackService.destroy(player.getId());
        flowerHarvestService.stopHarvest(player);
        zoneToolService.destroy(player);

        giftCraftService.cancel(player);

        giftDeliveryService.resetPlayer(player);
    }

    private void clearProduction(NewYearPlayer player) {
        for (GameResource resource : player.getInventory().getItems(GameResource.class)) {
            resource.setValue(BigNumber.ZERO.copy());
        }

        for (GameObject item : new ArrayList<>(player.getInventory().getItems().values())) {
            if (item instanceof NewYearResourceObject
                    || item instanceof Toy
                    || item instanceof Gift) {
                playerService.takeItem(player, item);
            }
        }

        recyclerService.resetForRebirth(player);
        player.setWrappingPaperCraft(new WrappingPaperCraftState());
        player.getToyMachineCooldownEndsAt().clear();

        giftStorageService.resetPlayer(player);

        player.setElfWorkforce(new ElfWorkforceState());
        player.setPendingElfOfflineReport(null);
    }

    private void restoreInitialState(NewYearPlayer player) {
        toolService.resetForRebirth(player);
        elfSimulationService.initializeFresh(player);

        flowerService.resetForRebirth(player);
        elfVisualService.enable(player);
    }
}

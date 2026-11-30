package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.elf.ElfVisualService;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.attack.FlowerAttackService;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.snow.SnowMiningService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.jhonnik.newyear.tree.TreeService;

/**
 * Everything that has to be stopped for a player, in one place: when the player leaves and when they are reborn.
 * A new feature with per-player work adds itself here and nowhere else.
 */
public class NewYearPlayerSession {

    private final ElfVisualService elfVisualService;
    private final NewYearOfflineSimulationService offlineSimulationService;
    private final GiftCraftService giftCraftService;
    private final TreeAttackService treeAttackService;
    private final SnowMiningService snowMiningService;
    private final TreeService treeService;
    private final ZoneToolService zoneToolService;
    private final FlowerAttackService flowerAttackService;
    private final FlowerService flowerService;
    private final GiftUpgradeService giftUpgradeService;

    public NewYearPlayerSession(
            ElfVisualService elfVisualService,
            NewYearOfflineSimulationService offlineSimulationService,
            GiftCraftService giftCraftService,
            TreeAttackService treeAttackService,
            SnowMiningService snowMiningService,
            TreeService treeService,
            ZoneToolService zoneToolService,
            FlowerAttackService flowerAttackService,
            FlowerService flowerService,
            GiftUpgradeService giftUpgradeService
    ) {
        this.elfVisualService = elfVisualService;
        this.offlineSimulationService = offlineSimulationService;
        this.giftCraftService = giftCraftService;
        this.treeAttackService = treeAttackService;
        this.snowMiningService = snowMiningService;
        this.treeService = treeService;
        this.zoneToolService = zoneToolService;
        this.flowerAttackService = flowerAttackService;
        this.flowerService = flowerService;
        this.giftUpgradeService = giftUpgradeService;
    }

    /**
     * Stops what the player is doing right now: attacks, crafts, tools and elves. Used by a rebirth, the player stays.
     */
    public void stopActions(NewYearPlayer player) {
        elfVisualService.disable(player);
        treeAttackService.destroy(player.getId());
        flowerAttackService.stopAttack(player);
        zoneToolService.destroy(player);
        giftCraftService.cancel(player);
    }

    /**
     * The player leaves: the offline progress is counted up to now and everything of the player is released.
     */
    public void release(NewYearPlayer player) {
        elfVisualService.disable(player);
        offlineSimulationService.destroy(player);

        giftCraftService.cancel(player);
        treeAttackService.destroy(player.getId());
        snowMiningService.destroy(player);
        treeService.destroy(player);
        zoneToolService.destroy(player);
        flowerAttackService.destroy(player);
        flowerService.destroy(player);
        giftUpgradeService.destroy(player.getId());
    }

}

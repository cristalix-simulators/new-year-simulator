package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;

import java.util.UUID;

public class TreeHitService {

    private final TreeService treeService;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final ConfigSupplier<TreeConfig> treeConfig;

    public TreeHitService(
            TreeService treeService,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            ConfigSupplier<TreeConfig> treeConfig
    ) {
        this.treeService = treeService;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.treeConfig = treeConfig;
    }

    public TreeHitResult hit(NewYearPlayer player, UUID worldId, long blockKey) {
        TreeHitResult result = treeService.hit(player, worldId, blockKey);

        if (result == null || !result.wasApplied()) {
            return result;
        }

        giveWood(player, result.removedDurability());
        return result;
    }

    private boolean giveWood(NewYearPlayer player, int amount) {
        String resourceName = treeConfig.get().getResourceName();

        Wood existingWood = player.getInventory()
                .<Wood>getItem(NewYearResourceObject.SECTION, resourceName)
                .orElse(null);

        if (existingWood != null) {
            existingWood.getQuantity().add(amount);
            return true;
        }

        Wood wood = gameObjectService.create(resourceName);
        wood.getQuantity().add(amount);

        return playerService.addItem(player, wood);
    }
}

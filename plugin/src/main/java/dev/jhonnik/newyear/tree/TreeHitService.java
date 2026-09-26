package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.notification.NotificationService;

import java.util.UUID;

public class TreeHitService {

    private final TreeService treeService;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final ConfigSupplier<TreeConfig> treeConfig;
    private final TreeSnowflakeContributionService snowflakeContributionService;

    public TreeHitService(
            TreeService treeService,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            ConfigSupplier<TreeConfig> treeConfig,
            TreeSnowflakeContributionService snowflakeContributionService
    ) {
        this.treeService = treeService;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.treeConfig = treeConfig;
        this.snowflakeContributionService = snowflakeContributionService;
    }

    public TreeHitResult hit(NewYearPlayer player, UUID worldId, long blockKey) {
        Tree tree = treeService.getTree(worldId, blockKey).orElse(null);

        if (tree == null) {
            return null;
        }

        TreeHitResult result = treeService.hit(player, worldId, blockKey);

        if (result == null || !result.wasApplied()) {
            return result;
        }

        boolean woodAdded = giveWood(
                player,
                result.removedDurability(),
                tree.getPlacement().definition().getLevel()
        );

        if (woodAdded) {
            snowflakeContributionService.record(
                    tree,
                    player,
                    result.removedDurability()
            );
        }

        if (result.destroyed()) {
            snowflakeContributionService.complete(tree);
        }

        return result;
    }

    private boolean giveWood(NewYearPlayer player, int amount, int level) {
        String resourceName = treeConfig.get().getResourceName();

        Wood wood = gameObjectService.create(resourceName);
        wood.setLevel(level);
        wood.getQuantity().add(amount);

        boolean added = playerService.addItem(player, wood);

        if (added) {
            NotificationService.send(
                    player,
                    "§aВы получили древесину: §f%s §7×%d",
                    wood.getDisplayName(),
                    amount
            );
        }

        return added;
    }
}

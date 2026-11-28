package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.cat.CatPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;

import java.util.UUID;

public class TreeHitService {

    private final ArtifactService artifactService;
    private final TreeService treeService;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final ConfigSupplier<TreeConfig> treeConfig;
    private final TreeSnowflakeContributionService snowflakeContributionService;
    private final NewYearStatService newYearStatService;
    private final MessageService messageService;

    public TreeHitService(
            TreeService treeService,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            ConfigSupplier<TreeConfig> treeConfig,
            TreeSnowflakeContributionService snowflakeContributionService,
            NewYearStatService newYearStatService,
            MessageService messageService,
            ArtifactService artifactService
    ) {
        this.artifactService = artifactService;
        this.treeService = treeService;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.treeConfig = treeConfig;
        this.snowflakeContributionService = snowflakeContributionService;
        this.newYearStatService = newYearStatService;
        this.messageService = messageService;
    }

    public TreeHitResult hit(NewYearPlayer player, UUID worldId, long blockKey) {
        Tree tree = treeService.getTree(player, worldId, blockKey).orElse(null);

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
            artifactService.tryDropFromTree(player, result.destroyed());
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

        amount = newYearStatService.applyDiscreteBonus(
                player,
                amount,
                NewYearStat.PRODUCTION_BONUS
        );

        Wood wood = gameObjectService.create(resourceName);
        wood.setLevel(level);
        wood.setQuantity(wood.getQuantity().add(amount));

        boolean added = playerService.addItem(player, wood);

        if (added) {
            player.incrementStatistic(CatPayload.WOOD_STAT, new BigNumber(amount));
            messageService.send(
                    player.getPlayer(),
                    ResourcePickupPayload.CHANNEL,
                    new ResourcePickupPayload("wood:" + wood.getName() + ":" + level, wood, amount, null,
                            player.getStatistic(CatPayload.WOOD_STAT).toLong())
            );
        }

        return added;
    }
}

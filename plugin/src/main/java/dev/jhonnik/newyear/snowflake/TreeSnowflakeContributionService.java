package dev.jhonnik.newyear.snowflake;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tree.Tree;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.matswuuu.simulator.number.BigNumber;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TreeSnowflakeContributionService {

    private final Map<Tree, Map<UUID, BigNumber>> contributions = new HashMap<>();

    private final SnowflakeService snowflakeService;
    private final TreeToolStatsService treeToolStatsService;

    public TreeSnowflakeContributionService(SnowflakeService snowflakeService, TreeToolStatsService treeToolStatsService) {
        this.snowflakeService = snowflakeService;
        this.treeToolStatsService = treeToolStatsService;
    }

    public void record(Tree tree, NewYearPlayer player, int collectedWood) {
        contributions.computeIfAbsent(tree, ignored -> new HashMap<>())
                .compute(
                        player.getId(),
                        (playerId, current) -> {
                            if (current == null) {
                                return new BigNumber(collectedWood);
                            }
                            return current.add(collectedWood);
                        }
                );
    }

    public void complete(Tree tree) {
        Map<UUID, BigNumber> treeContributions = contributions.remove(tree);
        if (treeContributions == null) return;

        int treeLevel = tree.getPlacement().definition().getLevel();

        treeContributions.forEach((playerId, collectedWood) -> {
            Player bukkitPlayer = Bukkit.getPlayer(playerId);

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                return;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null) return;

            snowflakeService.giveForTree(
                    player,
                    treeLevel,
                    collectedWood,
                    treeToolStatsService.getSnowflakeMultiplier(player)
            );
        });
    }

    public void clear(Tree tree) {
        contributions.remove(tree);
    }
}

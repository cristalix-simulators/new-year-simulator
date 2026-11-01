package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tree.structure.TreePlacement;
import dev.jhonnik.newyear.tree.structure.TreePlacementService;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

public class TreeService {

    private final List<Tree> trees = new ArrayList<>();
    private final Map<TreeBlockKey, Tree> treesByBlock = new HashMap<>();
    private final TreePlacementService placementService;
    private final TreeToolStatsService toolStatsService;

    public TreeService(
            TreePlacementService placementService,
            TreeToolStatsService toolStatsService
    ) {
        this.placementService = placementService;
        this.toolStatsService = toolStatsService;

        initializeTrees();
    }

    private void initializeTrees() {
        for (TreePlacement placement : placementService.getPlacements()) {
            Tree tree = new Tree(placement);

            trees.add(tree);
            indexBlocks(tree);
        }
    }

    private void indexBlocks(Tree tree) {
        TreePlacement placement = tree.getPlacement();
        UUID worldId = placement.position().worldId();

        for (CustomBlockData block : placement.blocks()) {
            TreeBlockKey key = new TreeBlockKey(worldId, block.getKey());
            Tree previous = treesByBlock.putIfAbsent(key, tree);

            if (previous != null && previous != tree) {
                throw new IllegalStateException(
                        "Tree structures overlap at " + block.getX() + ", " + block.getY() + ", " + block.getZ()
                );
            }
        }
    }

    public Optional<Tree> getTree(UUID worldId, long blockKey) {
        return Optional.ofNullable(treesByBlock.get(new TreeBlockKey(worldId, blockKey)));
    }

    public void initializePlayer(NewYearPlayer simulatorPlayer) {
        for (Tree tree : trees) {
            applyTreeState(simulatorPlayer, tree, false);
        }
    }

    private void applyTreeState(NewYearPlayer simulatorPlayer, Tree tree, boolean sendChanges) {
        TreePlacement placement = tree.getPlacement();
        UUID worldId = placement.position().worldId();

        CustomWorldData worldData = simulatorPlayer.getOrAddWorldData(worldId);

        List<CustomBlockData> changedBlocks =
                new ArrayList<>();

        for (CustomBlockData source : placement.blocks()) {
            CustomBlockData target = worldData.getOrAddBlock(
                    source.getKey(),
                    _ -> new CustomBlockData(source)
            );

            if (tree.isSpawned()) {
                applyTreeBlock(target, source);
            } else {
                applyAir(target);
            }

            changedBlocks.add(target);
        }

        if (sendChanges) {
            sendChanges(simulatorPlayer, worldId, changedBlocks);
        }
    }

    private void applyTreeBlock(CustomBlockData target, CustomBlockData source) {
        target.setTypeId(source.getTypeId());
        target.setData(source.getData());
    }

    public TreeHitResult hit(NewYearPlayer player, UUID worldId, long blockKey) {
        return hit(player, worldId, blockKey, 1.0);
    }

    public TreeHitResult hit(NewYearPlayer player, UUID worldId, long blockKey, double multiplier) {
        Tree tree = treesByBlock.get(new TreeBlockKey(worldId, blockKey));

        if (tree == null) {
            return null;
        }

        int strength = toolStatsService.getStrength(player);

        if (strength <= 0) {
            return TreeHitResult.ignored(
                    tree.getDurability(),
                    tree.getMaxDurability()
            );
        }

        int damage = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, Math.round(strength * multiplier)));
        TreeHitResult result = tree.hit(damage, System.currentTimeMillis());

        if (result.destroyed()) {
            broadcastTreeState(tree);
        }

        return result;
    }

    private void applyAir(CustomBlockData target) {
        target.setTypeId(getAirTypeId());
        target.setData((byte) 0);
    }

    private int getAirTypeId() {
        return Material.AIR.getId();
    }

    private void broadcastTreeState(Tree tree) {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer simulatorPlayer = bukkitPlayer.getBungeePlayer();

            if (simulatorPlayer != null) {
                applyTreeState(simulatorPlayer, tree, true);
            }
        }
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();

        for (Tree tree : trees) {
            if (tree.tryRespawn(now)) {
                broadcastTreeState(tree);
            }
        }
    }

    private void sendChanges(NewYearPlayer simulatorPlayer, UUID worldId, List<CustomBlockData> blocks) {
        Player player = simulatorPlayer.getPlayer();

        if (player == null || !player.getWorld().getUID().equals(worldId)) {
            return;
        }

        World world = Bukkit.getWorld(worldId);

        if (world != null) {
            PlayerUtils.sendBlockChanges(player, world, blocks);
        }
    }

    public List<Tree> getTrees() {
        return List.copyOf(trees);
    }

    public void refreshPlayer(NewYearPlayer player) {
        for (Tree tree : trees) {
            applyTreeState(player, tree, true);
        }
    }
}

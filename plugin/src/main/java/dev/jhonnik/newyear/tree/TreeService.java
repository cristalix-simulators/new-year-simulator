package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tree.structure.TreePlacement;
import dev.jhonnik.newyear.tree.structure.TreePlacementService;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.jhonnik.newyear.nature.donate.NatureRespawnDonateProcessor;
import dev.jhonnik.newyear.snowflake.TreeSnowflakeContributionService;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

public class TreeService {

    private final Map<TreeBlockKey, TreePlacement> placementsByBlock = new HashMap<>();
    private final TreePlacementService placementService;
    private final TreeToolStatsService toolStatsService;
    private final TreeSnowflakeContributionService snowflakeContributionService;

    public TreeService(
            TreePlacementService placementService,
            TreeToolStatsService toolStatsService,
            TreeSnowflakeContributionService snowflakeContributionService
    ) {
        this.placementService = placementService;
        this.toolStatsService = toolStatsService;
        this.snowflakeContributionService = snowflakeContributionService;

        initializeTrees();
    }

    private void initializeTrees() {
        for (TreePlacement placement : placementService.getPlacements()) {
            indexBlocks(placement);
        }
    }

    private void indexBlocks(TreePlacement placement) {
        UUID worldId = placement.position().worldId();

        for (CustomBlockData block : placement.blocks()) {
            TreeBlockKey key = new TreeBlockKey(worldId, block.getKey());
            TreePlacement previous = placementsByBlock.putIfAbsent(key, placement);

            if (previous != null && previous != placement) {
                throw new IllegalStateException(
                        "Tree structures overlap at " + block.getX() + ", " + block.getY() + ", " + block.getZ()
                );
            }
        }
    }

    public Optional<Tree> getTree(NewYearPlayer player, UUID worldId, long blockKey) {
        TreePlacement placement = placementsByBlock.get(new TreeBlockKey(worldId, blockKey));
        return placement == null ? Optional.empty()
                : Optional.ofNullable(player.getTrees().get(placement.position()));
    }

    public void initializePlayer(NewYearPlayer simulatorPlayer) {
        destroy(simulatorPlayer);
        for (TreePlacement placement : placementService.getPlacements()) {
            Tree tree = new Tree(placement);
            simulatorPlayer.getTrees().put(placement.position(), tree);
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
        Tree tree = getTree(player, worldId, blockKey).orElse(null);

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

        TreeHitResult result = tree.hit(strength, System.currentTimeMillis(),
                NatureRespawnDonateProcessor.getRespawnMillis(player,
                        tree.getPlacement().definition().getRespawnInterval().toMillis()));

        if (result.destroyed()) {
            applyTreeState(player, tree, true);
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

    public void tickRespawns() {
        long now = System.currentTimeMillis();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null) continue;
            for (Tree tree : player.getTrees().values()) {
                if (tree.tryRespawn(now)) {
                    applyTreeState(player, tree, true);
                }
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

    public List<Tree> getTrees(NewYearPlayer player) {
        return List.copyOf(player.getTrees().values());
    }

    public void refreshPlayer(NewYearPlayer player) {
        for (Tree tree : player.getTrees().values()) {
            applyTreeState(player, tree, true);
        }
    }

    public void destroy(NewYearPlayer player) {
        player.getTrees().values().forEach(snowflakeContributionService::clear);
        player.getTrees().clear();
    }
}

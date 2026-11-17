package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.UUID;

public class TreeTargetService {

    private static final double MAX_DISTANCE = 4.0;
    private static final double STEP = 0.1;

    private final TreeService treeService;

    public TreeTargetService(TreeService treeService) {
        this.treeService = treeService;
    }

    public TreeTarget findTarget(Player bukkitPlayer, NewYearPlayer player) {
        Location eye = bukkitPlayer.getEyeLocation();

        return findTarget(
                bukkitPlayer,
                player,
                eye,
                eye.getDirection().normalize()
        );
    }

    @SuppressWarnings("deprecation")
    public TreeTarget findTarget(
            Player bukkitPlayer,
            NewYearPlayer player,
            Location eye,
            Vector direction
    ) {
        UUID worldId = bukkitPlayer.getWorld().getUID();
        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);

        int previousX = Integer.MIN_VALUE;
        int previousY = Integer.MIN_VALUE;
        int previousZ = Integer.MIN_VALUE;

        for (double distance = 0; distance <= MAX_DISTANCE; distance += STEP) {
            int x = (int) Math.floor(eye.getX() + direction.getX() * distance);
            int y = (int) Math.floor(eye.getY() + direction.getY() * distance);
            int z = (int) Math.floor(eye.getZ() + direction.getZ() * distance);

            if (x == previousX && y == previousY && z == previousZ) {
                continue;
            }

            previousX = x;
            previousY = y;
            previousZ = z;

            long blockKey = WorldUtils.getBlockKey(x, y, z);

            CustomBlockData blockData = null;
            if (worldData != null) {
                blockData = worldData.getBlock(blockKey).orElse(null);
            }

            int typeId;
            if (blockData != null) {
                typeId = blockData.getTypeId();
            } else {
                typeId = bukkitPlayer.getWorld()
                        .getBlockAt(x, y, z)
                        .getTypeId();
            }

            if (typeId == Material.AIR.getId()) {
                continue;
            }

            Material material = Material.getMaterial(typeId);
            if (material == null || !material.isSolid()) {
                continue;
            }

            Tree tree = treeService.getTree(player, worldId, blockKey).orElse(null);
            if (tree == null || !tree.isSpawned()) {
                return null;
            }

            TreeRayIntersection.Hit surface = TreeRayIntersection.intersect(
                    eye.getX(), eye.getY(), eye.getZ(), direction.getX(), direction.getY(), direction.getZ(),
                    x, y, z, MAX_DISTANCE
            );
            return surface == null ? null : new TreeTarget(worldId, blockKey, tree, surface,
                    material == Material.LOG || material == Material.LOG_2);
        }

        return null;
    }
}

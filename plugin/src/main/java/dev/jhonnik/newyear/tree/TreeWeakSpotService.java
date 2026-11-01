package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class TreeWeakSpotService {

    private static final int[][] FACES = {
        {
            -1, 0
        },
        {
            1, 0
        },
        {
            0, -1
        },
        {
            0, 1
        }
    };

    private final ConfigSupplier<TreeConfig> config;
    private final MessageService messages;
    private final TreeTargetService targets;

    private final Map<UUID, Spot> spots = new HashMap<>();

    public TreeWeakSpotService(
            ConfigSupplier<TreeConfig> config,
            MessageService messages,
            TreeTargetService targets
    ) {
        this.config = config;
        this.messages = messages;
        this.targets = targets;
    }

    public void focus(Player player, TreeTarget target) {
        if (target == null || !target.tree().isSpawned() || target.surface().ny() != 0) {
            clear(player);
            return;
        }

        Spot current = spots.get(player.getUniqueId());

        if (current == null
                || current.tree() != target.tree()
                || current.blockKey() != target.blockKey()
                || current.view().getNormalX() != target.surface().nx()
                || current.view().getNormalZ() != target.surface().nz()) {
            move(player, target);
        }
    }

    public boolean matches(Player player, TreeTarget target) {
        Spot spot = spots.get(player.getUniqueId());

        return spot != null
                && spot.tree() == target.tree()
                && spot.blockKey() == target.blockKey()
                && contains(spot.view(), target.surface());
    }

    private boolean contains(
            TreeWeakSpotPayload view,
            TreeRayIntersection.Hit hit
    ) {
        if (hit.nx() != view.getNormalX()
                || hit.nz() != view.getNormalZ()) {
            return false;
        }

        double horizontal = hit.nx() == 0
                ? hit.x() - view.getX()
                : hit.z() - view.getZ();

        double vertical = hit.y() - view.getY();
        double radius = view.getHalfSize();

        double absHorizontal = Math.abs(horizontal);
        double absVertical = Math.abs(vertical);

        return absHorizontal <= radius
                && absVertical <= radius
                && absHorizontal + absVertical <= Math.sqrt(2.0) * radius;
    }

    public void move(Player player, TreeTarget target) {
        if (!target.tree().isSpawned() || target.surface().ny() != 0) {
            clear(player);
            return;
        }

        int x = WorldUtils.getBlockX(target.blockKey());
        int y = WorldUtils.getBlockY(target.blockKey());
        int z = WorldUtils.getBlockZ(target.blockKey());

        TreeRayIntersection.Hit hit = target.surface();
        Spot previous = spots.get(player.getUniqueId());

        double radius = config.get().getWeakSpotHalfSize();
        List<Spot> candidates = new ArrayList<>();

        for (double horizontal : new double[]{
            0.25, 0.75
        }) {
            for (double vertical : new double[]{
                0.25, 0.75
            }) {
                double pointX = hit.nx() == 0
                        ? x + horizontal
                        : x + (hit.nx() > 0 ? 1 : 0);

                double pointZ = hit.nz() == 0
                        ? z + horizontal
                        : z + (hit.nz() > 0 ? 1 : 0);

                TreeWeakSpotPayload view = new TreeWeakSpotPayload(
                        true,
                        pointX,
                        y + vertical,
                        pointZ,
                        hit.nx(),
                        hit.nz(),
                        radius
                );

                Spot candidate = new Spot(
                        target.tree(),
                        target.blockKey(),
                        view
                );

                if (samePosition(previous, candidate)) {
                    continue;
                }

                if (contains(view, hit)) {
                    continue;
                }

                candidates.add(candidate);
            }
        }

        if (candidates.isEmpty()) {
            clear(player);
            return;
        }

        Spot next = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));

        spots.put(player.getUniqueId(), next);
        messages.send(player, TreeWeakSpotPayload.CHANNEL, next.view());
    }

    private boolean samePosition(Spot first, Spot second) {
        if (first == null || first.tree() != second.tree()) {
            return false;
        }

        TreeWeakSpotPayload a = first.view();
        TreeWeakSpotPayload b = second.view();

        return a.getX() == b.getX()
                && a.getY() == b.getY()
                && a.getZ() == b.getZ()
                && a.getNormalX() == b.getNormalX()
                && a.getNormalZ() == b.getNormalZ();
    }

    public double getDamageMultiplier() {
        return config.get().getWeakSpotDamageMultiplier();
    }

    public void clear(Player player) {
        if (spots.remove(player.getUniqueId()) != null) {
            messages.send(
                    player,
                    TreeWeakSpotPayload.CHANNEL,
                    TreeWeakSpotPayload.hidden()
            );
        }
    }

    public void destroy(UUID playerId) {
        spots.remove(playerId);
    }

    private record Spot(
            Tree tree,
            long blockKey,
            TreeWeakSpotPayload view
    ) {
    }
}

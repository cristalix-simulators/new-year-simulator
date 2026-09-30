package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.gift.storage.config.GiftStorageConfig;
import dev.jhonnik.newyear.gift.storage.config.GiftStorageDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GiftStorageStationService {

    private static final double INTERACTION_DISTANCE = 4.0;
    private static final double INTERACTION_DISTANCE_SQUARED = INTERACTION_DISTANCE * INTERACTION_DISTANCE;

    private final SimulatorWorldService worldService;
    private final VisualObjectService visualObjectService;
    private final GiftStorageMenu giftStorageMenu;
    private final ConfigSupplier<GiftStorageConfig> config;

    private final Map<UUID, GiftStorageVisualObject> storages = new HashMap<>();

    public GiftStorageStationService(
            SimulatorWorldService worldService,
            VisualObjectService visualObjectService,
            GiftStorageMenu giftStorageMenu,
            ConfigSupplier<GiftStorageConfig> config
    ) {
        this.worldService = worldService;
        this.visualObjectService = visualObjectService;
        this.giftStorageMenu = giftStorageMenu;
        this.config = config;
    }

    public void register() {
        List<GiftStorageVisualObject> visuals = new ArrayList<>();

        for (GiftStorageDefinition definition : config.get().getStorages()) {
            Location location = worldService.requireLocation(definition.getPoint());

            GiftStorageVisualObject visual = new GiftStorageVisualObject(location, definition);

            if (storages.putIfAbsent(visual.getId(), visual) != null) {
                throw new IllegalStateException(
                        "Duplicate gift storage visual id: " + visual.getId()
                );
            }

            visuals.add(visual);
        }

        visualObjectService.addVisualObjects(visuals);
    }

    public void open(NewYearPlayer player, UUID storageId) {
        GiftStorageVisualObject storage = storages.get(storageId);

        if (storage == null || !isNear(player, storage.getLocation())) {
            return;
        }

        giftStorageMenu.open(player);
    }

    public void refreshViews(NewYearPlayer player) {
        for (GiftStorageVisualObject storage : storages.values()) {
            visualObjectService.updateViewers(player, storage);
        }
    }

    private boolean isNear(NewYearPlayer player, Location storageLocation) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return false;
        }

        Location playerLocation = bukkitPlayer.getLocation();

        if (storageLocation.getWorld() == null || !storageLocation.getWorld().equals(playerLocation.getWorld())) {
            return false;
        }

        double x = playerLocation.getX() - storageLocation.getX();
        double y = playerLocation.getY() - storageLocation.getY();
        double z = playerLocation.getZ() - storageLocation.getZ();

        return x * x + y * y + z * z <= INTERACTION_DISTANCE_SQUARED;
    }
}
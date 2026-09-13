package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.visual.VisualObjectService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

public class FlowerHarvestService {

    private static final double MAX_DISTANCE_SQUARED = 16;

    private final Map<UUID, FlowerHarvestSession> sessions = new HashMap<>();

    private final FlowerHarvestSpeedProvider speedProvider;
    private final VisualObjectService visualObjectService;
    private final BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler;

    public FlowerHarvestService(
            FlowerHarvestSpeedProvider speedProvider,
            VisualObjectService visualObjectService,
            BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler
    ) {
        this.speedProvider = speedProvider;
        this.visualObjectService = visualObjectService;
        this.completionHandler = completionHandler;
    }

    public void startHarvest(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        if (!flower.isSpawned()) {
            return;
        }

        UUID playerId = simulatorPlayer.getId();
        FlowerHarvestSession currentSession = sessions.get(playerId);

        if (currentSession != null && currentSession.getFlower() == flower) {
            return;
        }

        sessions.put(playerId, new FlowerHarvestSession(playerId, flower));
    }

    public void stopHarvest(NewYearPlayer player) {
        stopHarvest(player.getId());
    }

    public void stopHarvest(UUID playerId) {
        sessions.remove(playerId);
    }

    public boolean isHarvesting(NewYearPlayer player) {
        return sessions.containsKey(player.getId());
    }

    public boolean isHarvesting(NewYearPlayer player, SpawnedFlower flower) {
        FlowerHarvestSession session = sessions.get(player.getId());

        return session != null && session.getFlower() == flower;
    }

    public void tick() {
        long now = System.currentTimeMillis();

        Iterator<Map.Entry<UUID, FlowerHarvestSession>> iterator =
                sessions.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, FlowerHarvestSession> entry = iterator.next();

            UUID playerId = entry.getKey();
            FlowerHarvestSession session = entry.getValue();

            Player bukkitPlayer = Bukkit.getPlayer(playerId);

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                iterator.remove();
                continue;
            }

            NewYearPlayer simulatorPlayer = bukkitPlayer.getBungeePlayer();
            SpawnedFlower flower = session.getFlower();

            if (!canContinue(bukkitPlayer, flower)) {
                iterator.remove();
                continue;
            }

            long elapsedMillis = session.updateAndGetElapsedMillis(now);

            double speedMultiplier = Math.max(
                    0,
                    speedProvider.getSpeedMultiplier(simulatorPlayer, flower)
            );

            flower.addHarvestProgress(elapsedMillis, speedMultiplier);

            visualObjectService.updateVisualObjects(flower.getVisualObject());

            if (!flower.isHarvestCompleted()) {
                continue;
            }

            iterator.remove();
            completionHandler.accept(simulatorPlayer, flower);
        }
    }

    private boolean canContinue(Player player, SpawnedFlower flower) {
        if (!flower.isSpawned()) {
            return false;
        }

        Location flowerLocation = flower.getVisualObject().getLocation();

        if (flowerLocation.getWorld() == null) {
            return false;
        }

        if (!flowerLocation.getWorld().getUID().equals(player.getWorld().getUID())) {
            return false;
        }

        return player.getLocation().distanceSquared(flowerLocation) <= MAX_DISTANCE_SQUARED;
    }

    public void destroy(NewYearPlayer player) {
        sessions.remove(player.getId());
    }
}
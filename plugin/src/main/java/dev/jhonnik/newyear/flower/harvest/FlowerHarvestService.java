package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

public class FlowerHarvestService {

    private final Map<UUID, FlowerHarvestSession> sessions = new HashMap<>();

    private final FlowerHarvestSpeedProvider speedProvider;
    private final MessageService messageService;
    private final BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler;

    public FlowerHarvestService(
            FlowerHarvestSpeedProvider speedProvider,
            MessageService messageService,
            BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler
    ) {
        this.speedProvider = speedProvider;
        this.messageService = messageService;
        this.completionHandler = completionHandler;
    }

    public void startHarvest(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        Player player = simulatorPlayer.getPlayer();

        if (player == null || !canContinue(player, flower)) {
            stopHarvest(simulatorPlayer);
            return;
        }

        UUID playerId = simulatorPlayer.getId();
        FlowerHarvestSession currentSession = sessions.get(playerId);

        if (currentSession != null && currentSession.getFlower() == flower) {
            sendStarted(simulatorPlayer, currentSession);
            return;
        }

        stopHarvest(playerId);

        double speedMultiplier = Math.max(0.0, speedProvider.getSpeedMultiplier(simulatorPlayer, flower));

        if (speedMultiplier <= 0.0) {
            sendStopped(simulatorPlayer, flower);
            return;
        }

        FlowerHarvestSession session = new FlowerHarvestSession(playerId, flower, speedMultiplier);

        sessions.put(playerId, session);
        sendStarted(simulatorPlayer, session);
    }

    public void stopHarvest(NewYearPlayer player) {
        stopHarvest(player.getId());
    }

    public void stopHarvest(UUID playerId) {
        FlowerHarvestSession session = sessions.remove(playerId);

        if (session == null) return;

        advance(session, System.currentTimeMillis());

        Player bukkitPlayer = Bukkit.getPlayer(playerId);

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        NewYearPlayer simulatorPlayer = bukkitPlayer.getBungeePlayer();

        if (simulatorPlayer != null) {
            sendStopped(simulatorPlayer, session.getFlower());
        }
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

            if (simulatorPlayer == null) {
                iterator.remove();
                continue;
            }

            SpawnedFlower flower = session.getFlower();

            if (!canContinue(bukkitPlayer, flower)) {
                advance(session, now);
                iterator.remove();
                sendStopped(simulatorPlayer, flower);
                continue;
            }

            advance(session, now);

            if (!flower.isHarvestCompleted()) {
                continue;
            }

            iterator.remove();
            completionHandler.accept(simulatorPlayer, flower);

            if (flower.isSpawned()) {
                flower.resetHarvestProgress();
                sendStopped(simulatorPlayer, flower);
            }
        }
    }

    private void advance(FlowerHarvestSession session, long now) {
        long elapsedMillis = session.updateAndGetElapsedMillis(now);

        session.getFlower().addHarvestProgress(
                elapsedMillis,
                session.getSpeedMultiplier()
        );
    }

    private void sendStarted(NewYearPlayer player, FlowerHarvestSession session) {
        SpawnedFlower flower = session.getFlower();
        double progress = flower.getHarvestProgressRatio();

        long baseRemainingMillis = Math.round(flower.getHarvestDurationMillis() * (1.0 - progress));

        long remainingMillis = (long) Math.ceil(baseRemainingMillis / session.getSpeedMultiplier());

        messageService.send(
                player.getPlayer(),
                FlowerHarvestStatePayload.CHANNEL,
                new FlowerHarvestStatePayload(
                        flower.getVisualObject().getId(),
                        true,
                        progress,
                        Math.max(1L, remainingMillis)
                )
        );
    }

    private void sendStopped(NewYearPlayer player, SpawnedFlower flower) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        messageService.send(
                bukkitPlayer,
                FlowerHarvestStatePayload.CHANNEL,
                new FlowerHarvestStatePayload(
                        flower.getVisualObject().getId(),
                        false,
                        flower.getHarvestProgressRatio(),
                        0L
                )
        );
    }

    private boolean canContinue(Player player, SpawnedFlower flower) {
        if (!flower.isSpawned()) return false;

        Location flowerLocation = flower.getVisualObject().getLocation();

        if (flowerLocation.getWorld() == null) return false;

        if (!flowerLocation.getWorld().getUID().equals(player.getWorld().getUID())) return false;

        Location playerLocation = player.getLocation();

        double deltaX = playerLocation.getX() - flowerLocation.getX();
        double deltaZ = playerLocation.getZ() - flowerLocation.getZ();

        return deltaX * deltaX + deltaZ * deltaZ <= FlowerHarvestConstants.MAX_DISTANCE_SQUARED;
    }

    public void destroy(NewYearPlayer player) {
        sessions.remove(player.getId());
    }
}
package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.UUID;

public class FlowerHarvestPayloadListener implements PayloadListener<FlowerHarvestPayload> {

    private static final double MAX_DISTANCE_SQUARED = 16;

    private final FlowerService flowerService;
    private final FlowerHarvestService harvestService;

    public FlowerHarvestPayloadListener(FlowerService flowerService, FlowerHarvestService harvestService) {
        this.flowerService = flowerService;
        this.harvestService = harvestService;
    }

    @Override
    public @NotNull String getChannel() {
        return FlowerHarvestPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull FlowerHarvestPayload payload) {
        NewYearPlayer simulatorPlayer = player.getBungeePlayer();

        if (!payload.isHarvesting()) {
            harvestService.stopHarvest(simulatorPlayer);
            return;
        }

        UUID flowerId = payload.getFlowerId();

        if (flowerId == null) {
            harvestService.stopHarvest(simulatorPlayer);
            return;
        }

        Optional<SpawnedFlower> flowerOptional = flowerService.getFlower(
                simulatorPlayer,
                flowerId
        );

        if (flowerOptional.isEmpty()) {
            harvestService.stopHarvest(simulatorPlayer);
            return;
        }

        SpawnedFlower flower = flowerOptional.get();

        if (!canHarvest(player, flower)) {
            harvestService.stopHarvest(simulatorPlayer);
            return;
        }

        harvestService.startHarvest(simulatorPlayer, flower);
    }

    private boolean canHarvest(Player player, SpawnedFlower flower) {
        Location flowerLocation = flower.getVisualObject().getLocation();

        if (flowerLocation.getWorld() == null) {
            return false;
        }

        if (!flowerLocation.getWorld().getUID().equals(player.getWorld().getUID())) {
            return false;
        }

        return player.getLocation().distanceSquared(flowerLocation) <= MAX_DISTANCE_SQUARED;
    }
}

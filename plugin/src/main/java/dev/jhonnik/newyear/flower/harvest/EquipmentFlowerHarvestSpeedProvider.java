package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.stat.NewYearStatService;

public class EquipmentFlowerHarvestSpeedProvider implements FlowerHarvestSpeedProvider {

    private final NewYearStatService newYearStatService;

    public EquipmentFlowerHarvestSpeedProvider(NewYearStatService newYearStatService) {
        this.newYearStatService = newYearStatService;
    }

    @Override
    public double getSpeedMultiplier(NewYearPlayer player, SpawnedFlower flower) {
        return newYearStatService.getMultiplierAsDouble(
                player,
                NewYearStat.HARVEST_SPEED
        );
    }
}

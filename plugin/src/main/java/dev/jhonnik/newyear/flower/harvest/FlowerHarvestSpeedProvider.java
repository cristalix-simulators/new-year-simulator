package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;

public interface FlowerHarvestSpeedProvider {

    double getSpeedMultiplier(NewYearPlayer simulatorPlayer, SpawnedFlower flower);
}

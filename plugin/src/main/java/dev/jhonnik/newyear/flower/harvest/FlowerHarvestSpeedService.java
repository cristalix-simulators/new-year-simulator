package dev.jhonnik.newyear.flower.harvest;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;

import java.util.ArrayList;
import java.util.List;

public class FlowerHarvestSpeedService implements FlowerHarvestSpeedProvider {

    private final List<FlowerHarvestSpeedProvider> providers = new ArrayList<>();

    public void registerProvider(FlowerHarvestSpeedProvider provider) {
        providers.add(provider);
    }

    @Override
    public double getSpeedMultiplier(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        double multiplier = 1.0;

        for (FlowerHarvestSpeedProvider provider : providers) {
            multiplier *= Math.max(0, provider.getSpeedMultiplier(simulatorPlayer, flower));
        }

        return multiplier;
    }
}

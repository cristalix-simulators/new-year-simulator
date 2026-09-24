package dev.jhonnik.newyear.toy;

import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.util.WeightedRandomPicker;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class ToyFactory implements GameObjectFactory<ToyDefinition, Toy> {

    private final ConfigSupplier<ToyConfig> toyConfig;

    public ToyFactory(ConfigSupplier<ToyConfig> toyConfig) {
        this.toyConfig = toyConfig;
    }

    @Override
    public Class<?> getDefinitionType() {
        return ToyDefinition.class;
    }

    @Override
    public Toy create(ToyDefinition toyDefinition) {
        ToyConfig config = toyConfig.get();
        Toy toy = new Toy();

        toy.setId(UUID.randomUUID());
        toy.setWeight(randomWeight(config.getMinWeight(), config.getMaxWeight()));
        toy.setCondition(pickCondition(config));
        toy.setRarity(pickRarity(config));

        normalize(toyDefinition, toy);
        return toy;
    }

    @Override
    public void normalize(ToyDefinition toyDefinition, Toy toy) {
        toy.setName(toyDefinition.getName());
        toy.setDisplayName(toyDefinition.getDisplayName());
        toy.setDescription(toyDefinition.getDescription());
        toy.setDisplay(toyDefinition.getModelDisplay());
    }

    private double randomWeight(double minWeight, double maxWeight) {
        double min = Math.min(minWeight, maxWeight);
        double max = Math.max(minWeight, maxWeight);

        if (min == max) {
            return min;
        }

        double weight = ThreadLocalRandom.current().nextDouble(min, max);
        return Math.round(weight * 100.0) / 100.0;
    }

    private ToyCondition pickCondition(ToyConfig config) {
        return new WeightedRandomPicker<>(
                config.getConditions().entrySet(),
                entry -> entry.getValue().doubleValue()
        ).pick().getKey();
    }

    private Rarity pickRarity(ToyConfig config) {
        return new WeightedRandomPicker<>(
                config.getRarities().entrySet(),
                entry -> entry.getValue().doubleValue()
        ).pick().getKey();
    }
}

package dev.jhonnik.newyear.toy;

import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.Stats;

import java.util.*;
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
    public Toy create(ToyDefinition definition) {
        return create(definition, null);
    }

    @Override
    public Toy create(ToyDefinition definition, SimulatorPlayer player) {
        ToyConfig config = toyConfig.get();

        double luck = player == null ? 0 : player.getStatValue(Stats.LUCK, BigNumber.ZERO).toDouble();

        if (!Double.isFinite(luck) || luck < 0) {
            throw new IllegalStateException("Invalid toy luck: " + luck);
        }

        Toy toy = new Toy();
        toy.setId(UUID.randomUUID());

        toy.setWeight(randomWeight(config.getMinWeight(), config.getMaxWeight()));

        toy.setCondition(pickWithLuck(config.getConditions(), luck));
        toy.setRarity(pickWithLuck(config.getRarities(), luck));

        normalize(definition, toy);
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

    private <E extends Enum<E>> E pickWithLuck(Map<E, Integer> weights, double luck) {
        List<Map.Entry<E, Integer>> entries = new ArrayList<>(weights.entrySet());

        entries.sort(Comparator.comparingInt(entry -> entry.getKey().ordinal()));

        double total = 0;

        for (Map.Entry<E, Integer> entry : entries) {
            Integer weight = entry.getValue();

            if (weight == null || weight < 0) {
                throw new IllegalStateException("Invalid toy weight: " + entry.getKey());
            }

            total += weight;
        }

        if (total <= 0) {
            throw new IllegalStateException("Toy weights must contain a positive value");
        }

        double random = ThreadLocalRandom.current().nextDouble();
        double quality = Math.pow(random, 1.0 / (1.0 + luck));
        double roll = quality * total;

        double accumulated = 0;
        E lastPositive = null;

        for (Map.Entry<E, Integer> entry : entries) {
            if (entry.getValue() == 0) {
                continue;
            }

            lastPositive = entry.getKey();
            accumulated += entry.getValue();

            if (roll < accumulated) {
                return entry.getKey();
            }
        }

        return lastPositive;
    }
}

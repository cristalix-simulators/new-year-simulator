package dev.jhonnik.newyear.santa;

import dev.matswuuu.simulator.rare.Rarity;

import java.util.Map;

public final class SantaBagContribution {

    private SantaBagContribution() {
    }

    public static int points(Map<Rarity, Integer> weights, Rarity rarity) {
        return weights == null || rarity == null ? 1 : weights.getOrDefault(rarity, 1);
    }
}

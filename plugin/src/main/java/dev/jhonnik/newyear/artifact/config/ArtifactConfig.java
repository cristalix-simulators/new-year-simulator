package dev.jhonnik.newyear.artifact.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.*;

@Data
public class ArtifactConfig implements GameObjectConfig {

    @Min(1)
    private int maxActiveArtifacts = 4;

    @DecimalMin("1.0")
    private double treeFinalHitChanceMultiplier = 10.0;

    @DecimalMin("1.0")
    private double treeFinalHitRarityMultiplier = 2.0;

    @DecimalMin("1.0")
    private double bloomChanceMultiplier = 3.0;

    @DecimalMin("1.0")
    private double bloomRarityMultiplier = 2.0;

    /**
     * The chance of an artifact from a fully cleared snow pile. Shovels have no drop upgrade, so it is the same for
     * everybody.
     */
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double snowDropChance = 0.001;

    @NotEmpty
    private Map<Rarity, Double> rarityWeights = new EnumMap<>(Rarity.class);

    @NotNull
    private Map<Rarity, @NotNull @DecimalMin("1.0") Double> flowerRarityMultipliers = new EnumMap<>(Rarity.class);

    @NotEmpty
    private Map<Rarity, @Valid StatRangeSet> rarityStats = new EnumMap<>(Rarity.class);

    @NotEmpty
    private List<@Valid ArtifactDefinition> artifacts = new ArrayList<>();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return artifacts;
    }

    @AssertTrue(message = "Artifact rarities require positive weights and valid stat count ranges")
    public boolean isRarityConfigurationValid() {
        if (artifacts == null || rarityWeights == null || rarityStats == null || flowerRarityMultipliers == null) {
            return false;
        }
        if (flowerRarityMultipliers.values().stream()
                .anyMatch(value -> value == null || !Double.isFinite(value) || value < 1.0)) {
            return false;
        }
        for (double multiplier : new double[]{treeFinalHitChanceMultiplier, treeFinalHitRarityMultiplier,
                bloomChanceMultiplier, bloomRarityMultiplier}) {
            if (!Double.isFinite(multiplier) || multiplier < 1.0) {
                return false;
            }
        }
        Set<String> names = new HashSet<>();
        for (ArtifactDefinition definition : artifacts) {
            if (definition == null || !names.add(definition.getName()) || definition.getRarity() == null) {
                return false;
            }
            Double weight = rarityWeights.get(definition.getRarity());
            StatRangeSet ranges = rarityStats.get(definition.getRarity());
            if (weight == null || !Double.isFinite(weight) || weight <= 0
                    || ranges == null || ranges.getCount() == null || ranges.getStats() == null
                    || ranges.getCount().getMin() < 1
                    || ranges.getCount().getMax() < ranges.getCount().getMin()
                    || ranges.getCount().getMax() > ranges.getStats().size()) {
                return false;
            }
        }
        return true;
    }
}

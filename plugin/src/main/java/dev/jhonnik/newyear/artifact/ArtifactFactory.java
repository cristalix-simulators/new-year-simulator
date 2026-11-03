package dev.jhonnik.newyear.artifact;

import dev.jhonnik.newyear.artifact.config.ArtifactConfig;
import dev.jhonnik.newyear.artifact.config.ArtifactDefinition;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.Stats;
import dev.matswuuu.simulator.stat.range.StatRangeSet;

import java.util.UUID;

public class ArtifactFactory implements GameObjectFactory<ArtifactDefinition, Artifact> {

    private final ConfigSupplier<ArtifactConfig> config;
    private final StatService stats;
    private final NewYearStatService playerStats;

    public ArtifactFactory(
            ConfigSupplier<ArtifactConfig> config,
            StatService stats,
            NewYearStatService playerStats
    ) {
        this.config = config;
        this.stats = stats;
        this.playerStats = playerStats;
    }

    @Override
    public Class<?> getDefinitionType() {
        return ArtifactDefinition.class;
    }

    @Override
    public Artifact create(ArtifactDefinition definition) {
        return create(definition, null);
    }

    @Override
    public Artifact create(ArtifactDefinition definition, SimulatorPlayer player) {
        Artifact artifact = new Artifact();
        artifact.setId(UUID.randomUUID());
        artifact.setName(definition.getName());
        double luck = player == null ? 0 : getLuck(playerStats, player);
        StatRangeSet ranges = config.get().getRarityStats().get(definition.getRarity());
        artifact.setRawStats(ranges.random(luck));
        normalize(definition, artifact);
        return artifact;
    }

    public static double getLuck(NewYearStatService stats, SimulatorPlayer player) {
        double luck = stats.getMultiplierAsDouble(player, Stats.LUCK);
        return Double.isNaN(luck) ? 0 : Math.max(0, Math.min(1_000_000, luck));
    }

    @Override
    public void normalize(ArtifactDefinition definition, Artifact artifact) {
        if (!definition.supports(artifact)) {
            return;
        }
        artifact.setDisplayName(definition.getDisplayName());
        artifact.setDescription(definition.getDescription());
        artifact.setRarity(definition.getRarity());
        artifact.setDisplay(definition.getDisplay());
        stats.normalize(artifact, config.get().getRarityStats().get(definition.getRarity()));
    }
}

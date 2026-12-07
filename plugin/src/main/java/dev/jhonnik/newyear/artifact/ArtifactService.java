package dev.jhonnik.newyear.artifact;

import dev.jhonnik.newyear.sound.NewYearSounds;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.artifact.config.ArtifactConfig;
import dev.jhonnik.newyear.artifact.config.ArtifactDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.rare.Rarity;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ArtifactService {

    private final ConfigSupplier<ArtifactConfig> config;
    private final GameObjectService objects;
    private final NewYearPlayerService players;
    private final NewYearStatService stats;
    private final ToolService tools;
    private final ZoneToolService zones;
    private final MessageService messages;

    public ArtifactService(
            ConfigSupplier<ArtifactConfig> config,
            GameObjectService objects,
            NewYearPlayerService players,
            NewYearStatService stats,
            ToolService tools,
            ZoneToolService zones,
            MessageService messages
    ) {
        this.config = config;
        this.objects = objects;
        this.players = players;
        this.stats = stats;
        this.tools = tools;
        this.zones = zones;
        this.messages = messages;
    }

    public int getMaxActiveArtifacts() {
        return config.get().getMaxActiveArtifacts();
    }

    public void initialize(NewYearPlayer player) {
        int selected = 0;

        for (Artifact artifact : player.getInventory().getItems(Artifact.class)) {
            if (artifact.isSelected() && ++selected > getMaxActiveArtifacts()) {
                artifact.setSelected(false);
            }
        }

        player.registerStatProvider(() -> player.getInventory().getItems(Artifact.class).stream()
                .filter(Artifact::isSelected)
                .limit(getMaxActiveArtifacts())
                .flatMap(artifact -> artifact.getStats().stream())
                .toList());
    }

    public void tryDropFromTree(NewYearPlayer player, boolean finalHit) {
        ArtifactConfig settings = config.get();

        tryDrop(
                player,
                "axe",
                finalHit ? settings.getTreeFinalHitChanceMultiplier() : 1.0,
                finalHit ? settings.getTreeFinalHitRarityMultiplier() : 1.0
        );
    }

    public void tryDropFromFlower(NewYearPlayer player, Rarity flowerRarity, boolean blooming) {
        ArtifactConfig settings = config.get();
        double rarityMultiplier = settings.getFlowerRarityMultipliers().getOrDefault(flowerRarity, 1.0);

        if (blooming) {
            rarityMultiplier *= settings.getBloomRarityMultiplier();
        }

        tryDrop(player, "shears", blooming ? settings.getBloomChanceMultiplier() : 1.0, rarityMultiplier);
    }

    public void tryDropFromSnow(NewYearPlayer player) {
        if (ThreadLocalRandom.current().nextDouble() < config.get().getSnowDropChance()) {
            drop(player, 1.0);
        }
    }

    private void tryDrop(NewYearPlayer player, String toolCategory, double chanceMultiplier, double rarityMultiplier) {
        if (!Double.isFinite(rarityMultiplier) || rarityMultiplier < 1.0
                || !Double.isFinite(chanceMultiplier) || chanceMultiplier < 1.0) {
            throw new IllegalArgumentException("Artifact drop multipliers must be finite and at least one");
        }

        Tool tool = zones.getActiveTool(player, toolCategory).orElse(null);

        if (tool == null) {
            return;
        }

        double chance = tools.getUpgradeDefinition(tool, Artifact.DROP_UPGRADE)
                .map(upgrade -> upgrade.getValue(tool.getUpgradeLevel(Artifact.DROP_UPGRADE)))
                .orElse(0.0);

        if (!Double.isFinite(chance) || chance <= 0
                || ThreadLocalRandom.current().nextDouble() >= Math.min(1.0, chance * chanceMultiplier)) {
            return;
        }

        drop(player, rarityMultiplier);
    }

    /**
     * Gives a random artifact, the rarity depends on the luck of the player.
     *
     * @return whether the player got it, which is not the case with a full inventory
     */
    public boolean drop(NewYearPlayer player, double rarityMultiplier) {
        ArtifactConfig settings = config.get();
        Map<Rarity, List<ArtifactDefinition>> groups = new EnumMap<>(Rarity.class);

        for (ArtifactDefinition definition : settings.getArtifacts()) {
            groups.computeIfAbsent(definition.getRarity(), key -> new ArrayList<>()).add(definition);
        }

        double luck = ArtifactFactory.getLuck(stats, player);
        Map<Rarity, Double> weights = new EnumMap<>(Rarity.class);
        double maximum = Double.NEGATIVE_INFINITY;

        for (Rarity rarity : groups.keySet()) {
            double weight = Math.log(settings.getRarityWeights().get(rarity))
                    + rarity.ordinal() * (Math.log1p(luck) + Math.log(rarityMultiplier));

            weights.put(rarity, weight);
            maximum = Math.max(maximum, weight);
        }

        double sum = 0;

        for (Map.Entry<Rarity, Double> entry : weights.entrySet()) {
            double weight = Math.exp(entry.getValue() - maximum);

            entry.setValue(weight);
            sum += weight;
        }

        if (sum <= 0 || !Double.isFinite(sum)) {
            return false;
        }
        double roll = ThreadLocalRandom.current().nextDouble(sum);
        Rarity chosen = weights.keySet().iterator().next();

        for (Map.Entry<Rarity, Double> entry : weights.entrySet()) {
            chosen = entry.getKey();
            roll -= entry.getValue();

            if (roll < 0) {
                break;
            }
        }

        List<ArtifactDefinition> pool = groups.get(chosen);
        ArtifactDefinition definition = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        Artifact artifact = objects.create(definition, player);

        if (!players.addItem(player, artifact)) {
            return false;
        }
        messages.send(
                player.getPlayer(),
                ResourcePickupPayload.CHANNEL,
                new ResourcePickupPayload("artifact:" + artifact.getId(), artifact, 1, null, 0L)
        );
        NewYearSounds.play(player.getPlayer(), NewYearSound.ARTIFACT_OBTAIN);
        return true;
    }
}

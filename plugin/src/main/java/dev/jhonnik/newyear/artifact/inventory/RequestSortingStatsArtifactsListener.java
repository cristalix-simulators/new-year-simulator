package dev.jhonnik.newyear.artifact.inventory;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.config.ArtifactConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.inventory.SortingStatsRequestPayload;
import dev.matswuuu.simulator.player.inventory.SortingStatsResponsePayload;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

public class RequestSortingStatsArtifactsListener implements PayloadListener<SortingStatsRequestPayload> {

    private final ConfigSupplier<ArtifactConfig> config;
    private final MessageService messages;

    public RequestSortingStatsArtifactsListener(
            ConfigSupplier<ArtifactConfig> config,
            MessageService messages
    ) {
        this.config = config;
        this.messages = messages;
    }

    @Override
    public @NotNull String getChannel() {
        return SortingStatsRequestPayload.REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull SortingStatsRequestPayload payload) {
        if (!Artifact.SECTION.equals(payload.getPageId())) {
            return;
        }
        if (player.getBungeePlayer() == null) {
            return;
        }

        Map<String, StatRange<?>> stats = new TreeMap<>();
        for (StatRangeSet ranges : config.get().getRarityStats().values()) {
            for (StatRange<?> range : ranges.getStats()) {
                stats.putIfAbsent(range.getName(), range);
            }
        }
        messages.send(player, SortingStatsRequestPayload.RESPONSE_CHANNEL,
                new SortingStatsResponsePayload(new ArrayList<>(stats.values())));
    }
}

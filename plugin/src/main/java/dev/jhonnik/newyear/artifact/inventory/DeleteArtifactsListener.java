package dev.jhonnik.newyear.artifact.inventory;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class DeleteArtifactsListener implements PayloadListener<DeleteItemsUpdatePayload> {

    private final NewYearPlayerService players;

    public DeleteArtifactsListener(NewYearPlayerService players) {
        this.players = players;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public void onMessage(@NotNull Player bukkitPlayer, @NotNull DeleteItemsUpdatePayload payload) {
        if (!Artifact.SECTION.equals(payload.getPageId()) || payload.getItemIds() == null) {
            return;
        }
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }
        Set<UUID> ids = player.getInventory().getItems(Artifact.class).stream()
                .filter(artifact -> !artifact.isLocked() && payload.getItemIds().contains(artifact.getId()))
                .map(Artifact::getId)
                .collect(Collectors.toSet());
        players.takeItemsByIds(player, ids);
        player.invalidateStatCache();
    }
}

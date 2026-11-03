package dev.jhonnik.newyear.artifact.inventory;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class RequestLoadArtifactsListener implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu menu;
    private final ArtifactService artifacts;
    public RequestLoadArtifactsListener(
            InventoryMenu menu,
            ArtifactService artifacts
    ) {
        this.menu = menu;
        this.artifacts = artifacts;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player bukkitPlayer, @NotNull RequestLoadItemsPayload payload) {
        if (!Artifact.SECTION.equals(payload.getPageId())) {
            return;
        }
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }
        menu.loadItems(player, Artifact.SECTION, artifacts.getMaxActiveArtifacts(),
                Math.max(0, payload.getOffset()), payload.getSortSettings());
    }
}

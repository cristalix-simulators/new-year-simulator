package dev.jhonnik.newyear.artifact.inventory;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.artifact.ArtifactUpdatePayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ArtifactSelectableItemUpdateListener implements PayloadListener<SelectableItemUpdatePayload> {

    private final ArtifactService artifacts;
    private final MessageService messages;
    public ArtifactSelectableItemUpdateListener(
            ArtifactService artifacts,
            MessageService messages
    ) {
        this.artifacts = artifacts;
        this.messages = messages;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-upd-item";
    }

    @Override
    public void onMessage(@NotNull Player bukkitPlayer, @NotNull SelectableItemUpdatePayload payload) {
        if (!Artifact.SECTION.equals(payload.getPageId()) || payload.getItemId() == null) {
            return;
        }
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }
        Artifact item = player.getInventory().getItems(Artifact.class).stream()
                .filter(artifact -> payload.getItemId().equals(artifact.getId()))
                .findFirst()
                .orElse(null);
        if (item == null) {
            return;
        }
        long selected = player.getInventory().getItems(Artifact.class).stream()
                .filter(Artifact::isSelected)
                .count();
        if (payload.isSelected() && !item.isSelected() && selected >= artifacts.getMaxActiveArtifacts()) {
            NotificationService.send(player, NewYearI18n.ARTIFACT_ACTIVE_LIMIT);
        } else {
            item.setSelected(payload.isSelected());
        }
        item.setLocked(payload.isLocked());
        player.invalidateStatCache();
        messages.send(bukkitPlayer, ArtifactUpdatePayload.CHANNEL,
                new ArtifactUpdatePayload(item.getId(), item.isSelected(), item.isLocked()));
    }
}

package dev.jhonnik.newyear.artifact.inventory;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.player.inventory.DeleteInventoryItemsListener;

/**
 * Deletes artifacts, except the locked ones.
 */
public class DeleteArtifactsListener extends DeleteInventoryItemsListener<Artifact> {

    public DeleteArtifactsListener(NewYearPlayerService playerService) {
        super(playerService, Artifact.SECTION, Artifact.class, Artifact::getId,
                (player, artifact) -> !artifact.isLocked());
    }

    @Override
    protected void afterDelete(NewYearPlayer player) {
        player.invalidateStatCache();
    }

}

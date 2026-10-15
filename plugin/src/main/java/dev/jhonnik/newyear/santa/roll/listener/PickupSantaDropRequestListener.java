package dev.jhonnik.newyear.santa.roll.listener;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.santa.roll.PickupSantaDropRequest;
import dev.jhonnik.newyear.santa.roll.SantaDropService;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class PickupSantaDropRequestListener implements PayloadListener<PickupSantaDropRequest> {

    private final SantaDropService dropService;

    public PickupSantaDropRequestListener(SantaDropService dropService) {
        this.dropService = dropService;
    }

    @Override
    public @NonNull String getChannel() {
        return PickupSantaDropRequest.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull PickupSantaDropRequest payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || !bukkitPlayer.isOnline()) {
            return;
        }

        dropService.pickup(player, payload);
    }
}
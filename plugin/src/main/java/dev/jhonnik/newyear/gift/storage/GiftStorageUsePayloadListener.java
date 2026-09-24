package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public class GiftStorageUsePayloadListener implements PayloadListener<GiftStorageUsePayload> {

    private final GiftStorageStationService stationService;

    public GiftStorageUsePayloadListener(GiftStorageStationService stationService) {
        this.stationService = stationService;
    }

    @Override
    public @NonNull String getChannel() {
        return GiftStorageUsePayload.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NotNull GiftStorageUsePayload payload) {
        if (payload.getStorageId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player != null) {
            stationService.open(player, payload.getStorageId());
        }
    }
}
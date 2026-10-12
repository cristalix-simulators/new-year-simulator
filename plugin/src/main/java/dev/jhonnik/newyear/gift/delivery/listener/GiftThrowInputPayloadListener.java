package dev.jhonnik.newyear.gift.delivery.listener;

import dev.jhonnik.newyear.gift.delivery.GiftThrowInputPayload;
import dev.jhonnik.newyear.gift.delivery.GiftThrowService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class GiftThrowInputPayloadListener implements PayloadListener<GiftThrowInputPayload> {

    private final GiftThrowService throwService;

    public GiftThrowInputPayloadListener(GiftThrowService throwService) {
        this.throwService = throwService;
    }

    @Override
    public @NonNull String getChannel() {
        return GiftThrowInputPayload.CHANNEL;
    }

    @Override
    public @NonNull Class<GiftThrowInputPayload> getPayloadType() {
        return GiftThrowInputPayload.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull GiftThrowInputPayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player != null) {
            throwService.handle(player, payload);
        }
    }
}
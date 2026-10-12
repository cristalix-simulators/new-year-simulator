package dev.jhonnik.newyear.gift.upgrade.listener;

import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;

public class GiftUpgradePayloadListener implements PayloadListener<GiftUpgradePayload.Request> {

    private final GiftUpgradeService upgradeService;

    public GiftUpgradePayloadListener(GiftUpgradeService upgradeService) {
        this.upgradeService = upgradeService;
    }

    @Override
    public @NonNull String getChannel() {
        return GiftUpgradePayload.REQUEST;
    }

    @Override
    public @NonNull Class<GiftUpgradePayload.Request> getPayloadType() {
        return GiftUpgradePayload.Request.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull GiftUpgradePayload.Request payload) {
        if (payload.getRequestId() == null || payload.getAction() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            return;
        }

        upgradeService.handle(player, payload);
    }
}

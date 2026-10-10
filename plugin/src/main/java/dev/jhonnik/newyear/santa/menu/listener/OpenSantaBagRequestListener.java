package dev.jhonnik.newyear.santa.menu.listener;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.santa.menu.OpenSantaBagRequest;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuService;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class OpenSantaBagRequestListener implements PayloadListener<OpenSantaBagRequest> {

    private final SantaBagMenuService menuService;

    public OpenSantaBagRequestListener(SantaBagMenuService menuService) {
        this.menuService = menuService;
    }

    @Override
    public @NonNull String getChannel() {
        return OpenSantaBagRequest.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull OpenSantaBagRequest payload) {
        if (payload.getRequestId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || !bukkitPlayer.isOnline()) {
            return;
        }

        menuService.open(player, payload.getRequestId(), payload.getWorldId());
    }
}
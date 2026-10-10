package dev.jhonnik.newyear.santa.menu.listener;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.santa.menu.ContributeSantaBagRequest;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuService;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class ContributeSantaBagRequestListener implements PayloadListener<ContributeSantaBagRequest> {

    private final SantaBagMenuService menuService;

    public ContributeSantaBagRequestListener(SantaBagMenuService menuService) {
        this.menuService = menuService;
    }

    @Override
    public @NonNull String getChannel() {
        return ContributeSantaBagRequest.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull ContributeSantaBagRequest payload) {
        if (payload.getRequestId() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || !bukkitPlayer.isOnline()) {
            return;
        }

        menuService.contribute(
                player,
                payload.getRequestId(),
                payload.getWorldId(),
                payload.getGiftIds()
        );
    }
}
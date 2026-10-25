package dev.jhonnik.newyear.cat.listener;

import dev.jhonnik.newyear.cat.CatPayload;
import dev.jhonnik.newyear.cat.CatService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class CatPayloadListener implements PayloadListener<CatPayload.Request>, Listener {

    private final CatService service;

    public CatPayloadListener(CatService service) {
        this.service = service;
    }

    @Override
    public @NonNull String getChannel() {
        return CatPayload.REQUEST_CHANNEL;
    }

    @Override
    public @NonNull Class<CatPayload.Request> getPayloadType() {
        return CatPayload.Request.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, CatPayload.@NonNull Request request) {
        if (!bukkitPlayer.isOnline()
                || request.getRequestId() == null
                || request.getAction() == null
                || request.getCatId() != null && request.getCatId().length() > 128) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || !player.isModsLoaded()) {
            return;
        }

        service.handle(player, request);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.forget(event.getPlayer().getUniqueId());
    }
}
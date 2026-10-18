package dev.jhonnik.newyear.patron.listener;

import dev.jhonnik.newyear.patron.PatronPayload;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PatronPayloadListener implements PayloadListener<PatronPayload.Request> {

    private final PatronService patronService;

    public PatronPayloadListener(PatronService patronService) {
        this.patronService = patronService;
    }

    @Override
    public @NonNull String getChannel() {
        return PatronPayload.REQUEST_CHANNEL;
    }

    @Override
    public @NonNull Class<PatronPayload.Request> getPayloadType() {
        return PatronPayload.Request.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, PatronPayload.@NonNull Request payload) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Patron requests must run on the Bukkit main thread");
        }

        if (payload.getRequestId() == null || payload.getAction() == null) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            return;
        }

        patronService.handle(player, payload);
    }
}
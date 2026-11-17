package dev.jhonnik.newyear.gift.sleigh.listener;

import dev.jhonnik.newyear.gift.sleigh.SleighPayload;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;

public final class SleighRequestListener implements PayloadListener<SleighPayload.Request> {

    private final SleighService service;

    public SleighRequestListener(SleighService service) {
        this.service = service;
    }

    @Override
    public String getChannel() {
        return SleighPayload.REQUEST;
    }

    @Override
    public Class<SleighPayload.Request> getPayloadType() {
        return SleighPayload.Request.class;
    }

    @Override
    public void onMessage(Player bukkitPlayer, SleighPayload.Request request) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player != null && player.isModsLoaded()) {
            service.handle(player, request);
        }
    }
}

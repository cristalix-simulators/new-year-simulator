package dev.jhonnik.newyear.abuse.listener;

import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.jhonnik.newyear.abuse.banner.AbuseBannerService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.donate.ClickDonateButtonPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ClickAbuseBannerListener implements PayloadListener<ClickDonateButtonPayload> {

    private final AbuseBannerService bannerService;

    public ClickAbuseBannerListener(AbuseBannerService bannerService) {
        this.bannerService = bannerService;
    }

    @Override
    public @NotNull Class<ClickDonateButtonPayload> getPayloadType() {
        return ClickDonateButtonPayload.class;
    }

    @Override
    public String getChannel() {
        return AbuseBannerData.CLICK_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, ClickDonateButtonPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer != null) {
            bannerService.click(simulatorPlayer, payload.getButtonId());
        }
    }

}

package dev.jhonnik.newyear.event.sumo;

import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

/**
 * Takes the key of the dash that a player pressed.
 */
public final class SnowSumoDashListener implements PayloadListener<SnowSumoPayload.Dash> {

    private final SnowSumoService sumoService;

    public SnowSumoDashListener(SnowSumoService sumoService) {
        this.sumoService = sumoService;
    }

    @Override
    public @NonNull String getChannel() {
        return SnowSumoPayload.DASH;
    }

    @Override
    public void onMessage(@NonNull Player player, SnowSumoPayload.Dash payload) {
        sumoService.onDash(player);
    }

}

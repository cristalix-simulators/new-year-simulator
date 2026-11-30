package dev.jhonnik.newyear.abuse.event.sumo;

import dev.jhonnik.newyear.abuse.AbuseRegisterPayload;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class SnowSumoRegisterListener implements PayloadListener<AbuseRegisterPayload> {

    private final SnowSumoService service;

    public SnowSumoRegisterListener(SnowSumoService service) {
        this.service = service;
    }

    @Override
    public @NonNull String getChannel() {
        return AbuseRegisterPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player player, AbuseRegisterPayload payload) {
        service.register(player, payload.getEventId(), payload.isRegister());
    }

}

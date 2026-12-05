package dev.jhonnik.newyear.abuse.event.listener;

import dev.jhonnik.newyear.abuse.AbuseRegisterPayload;
import dev.jhonnik.newyear.abuse.event.ArenaEventService;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public final class ArenaRegisterListener implements PayloadListener<AbuseRegisterPayload> {

    private final ArenaEventService eventService;

    public ArenaRegisterListener(ArenaEventService eventService) {
        this.eventService = eventService;
    }

    @Override
    public @NonNull String getChannel() {
        return AbuseRegisterPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player player, AbuseRegisterPayload payload) {
        eventService.register(player, payload.getEventId(), payload.isRegister());
    }

}

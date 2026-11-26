package dev.jhonnik.newyear.gift;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public final class GiftReservations implements Bean {

    private UUID playerId;
    private Set<UUID> giftIds = Collections.emptySet();

    @Override
    public void init() {
        MessageService.registerListener(GiftReservationsPayload.class, GiftReservationsPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    playerId = payload.getPlayerId();
                    giftIds = payload.getGiftIds() == null ? Collections.emptySet() : payload.getGiftIds();
                }));
        Enginex.registerEvent(GameTickPre.class, event -> {
            if (playerId != null && Enginex.getMinecraft().getPlayer() == null) {
                destroy();
            }
        });
    }

    public boolean contains(UUID inventoryOwner, Gift gift) {
        return inventoryOwner != null && inventoryOwner.equals(playerId) && giftIds.contains(gift.getId());
    }

    @Override
    public void destroy() {
        playerId = null;
        giftIds = Collections.emptySet();
    }
}

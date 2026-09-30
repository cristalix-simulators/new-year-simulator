package dev.jhonnik.newyear.player.hud.tophud;

import dev.jhonnik.newyear.gift.delivery.GiftDeliveryArrowVisibilityPayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.hud.TopHud;

import java.util.EnumSet;

public final class TopHudVisibility {

    private final TopHud topHud;
    private final EnumSet<TopHudBlocker> blockers = EnumSet.noneOf(TopHudBlocker.class);

    private boolean deliveryArrowHidden;


    public TopHudVisibility(TopHud topHud) {
        this.topHud = topHud;
    }


    public void setBlocked(TopHudBlocker blocker, boolean blocked) {
        if (blocked) {
            blockers.add(blocker);
        } else {
            blockers.remove(blocker);
        }

        boolean hidden = !blockers.isEmpty();
        topHud.setEnabled(!hidden);

        if (deliveryArrowHidden == hidden) {
            return;
        }

        deliveryArrowHidden = hidden;
        MessageService.get().sendJson(
                GiftDeliveryArrowVisibilityPayload.CHANNEL,
                new GiftDeliveryArrowVisibilityPayload(hidden)
        );
    }

    public boolean isBlocked() {
        return !blockers.isEmpty();
    }
}

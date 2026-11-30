package dev.jhonnik.newyear.santa.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.donate.OneTimePerkDonateProcessor;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class EventGiftCollectorDonateProcessor extends OneTimePerkDonateProcessor {

    public static final String ID = "auto-event-gift-collection";

    public EventGiftCollectorDonateProcessor(PerkService perkService) {
        super(perkService, ID,
                NewYearI18n.GIFT_ONE_EVENT_COLLECTOR,
                NewYearI18n.GIFT_EVENT_COLLECTOR_OWNED);
    }

}

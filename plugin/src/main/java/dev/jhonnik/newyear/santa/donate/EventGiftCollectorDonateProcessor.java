package dev.jhonnik.newyear.santa.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class EventGiftCollectorDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "auto-event-gift-collection";
    private final PerkService perkService;

    public EventGiftCollectorDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_ONE_EVENT_COLLECTOR);
        }
        return player.getPurchasedDonate().getOrDefault(ID, 0) > 0
                ? PurchaseStatus.denied(NewYearI18n.GIFT_EVENT_COLLECTOR_OWNED)
                : PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
    }
}

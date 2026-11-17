package dev.jhonnik.newyear.patron.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;

public final class PatronSlotDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final PatronService patronService;

    public PatronSlotDonateProcessor(PatronService patronService) {
        this.patronService = patronService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return patronService.getDonateSlotProduct().equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (!player.isModsLoaded() || player.getPatrons() == null) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_KEY_DONATE_PROCESSOR_DATA_NOT_LOADED);
        }

        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_SLOT_DONATE_PROCESSOR_ONLY_ONE_SLOT);
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_SLOT_DONATE_PROCESSOR_SLOT_ALREADY_OPEN);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        patronService.onDonateSlotPurchased(player);
    }
}
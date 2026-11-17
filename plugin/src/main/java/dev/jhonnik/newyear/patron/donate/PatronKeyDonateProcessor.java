package dev.jhonnik.newyear.patron.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;

public final class PatronKeyDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "patron-key";

    private final PatronService patronService;

    public PatronKeyDonateProcessor(PatronService patronService) {
        this.patronService = patronService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (!player.isModsLoaded()) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_KEY_DONATE_PROCESSOR_DATA_NOT_LOADED);
        }

        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_KEY_DONATE_PROCESSOR_ONE_SUMMON_PER_PURCHASE);
        }

        if (player.getPatrons().getKeys() == Long.MAX_VALUE) {
            return PurchaseStatus.denied(NewYearI18n.PATRON_PATRON_KEY_DONATE_PROCESSOR_KEY_LIMIT_REACHED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        patronService.grantKeys(player, 1);
    }
}
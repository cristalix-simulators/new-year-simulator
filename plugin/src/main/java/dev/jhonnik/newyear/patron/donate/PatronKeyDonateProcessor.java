package dev.jhonnik.newyear.patron.donate;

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
            return PurchaseStatus.denied("Данные ещё не загружены");
        }

        if (purchase.count() != 1) {
            return PurchaseStatus.denied("За одну покупку доступен один призыв");
        }

        if (player.getPatrons().getKeys() == Long.MAX_VALUE) {
            return PurchaseStatus.denied("Достигнут лимит ключей");
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        patronService.grantKeys(player, 1);
    }
}
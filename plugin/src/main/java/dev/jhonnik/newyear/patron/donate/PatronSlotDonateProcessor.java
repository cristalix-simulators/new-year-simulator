package dev.jhonnik.newyear.patron.donate;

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
            return PurchaseStatus.denied("Данные ещё не загружены");
        }

        if (purchase.count() != 1) {
            return PurchaseStatus.denied("Можно купить только один дополнительный слот");
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied("Этот слот уже открыт");
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        patronService.onDonateSlotPurchased(player);
    }
}
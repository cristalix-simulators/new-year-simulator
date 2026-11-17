package dev.jhonnik.newyear.cat.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.cat.CatService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;

public final class CatDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final CatService service;

    public CatDonateProcessor(CatService service) {
        this.service = service;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return service.findByProductId(purchase.id()).isPresent();
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        String catId = service.findByProductId(purchase.id()).orElse(null);

        if (!service.isEnabled() || catId == null) {
            return PurchaseStatus.denied(NewYearI18n.CAT_CAT_DONATE_PROCESSOR_CAT_UNAVAILABLE);
        }

        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.CAT_CAT_DONATE_PROCESSOR_ONLY_ONE_CAT);
        }

        if (player.getCats().getOwned().contains(catId)) {
            return PurchaseStatus.denied(NewYearI18n.CAT_CAT_DONATE_PROCESSOR_ALREADY_OWNED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        String catId = service.findByProductId(purchase.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Cat donation product is no longer configured: " + purchase.id()
                ));

        service.grant(player, catId);
    }
}
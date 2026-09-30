package dev.jhonnik.newyear.gift.storage.donate;

import dev.jhonnik.newyear.gift.storage.GiftStorageStationService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class GiftStorageDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final PerkService perkService;
    private final GiftStorageStationService stationService;

    public GiftStorageDonateProcessor(PerkService perkService, GiftStorageStationService stationService) {
        this.perkService = perkService;
        this.stationService = stationService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return NewYearPlayer.GIFT_STORAGE_DONATE_ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied("Можно купить только одно расширение");
        }

        if (player.getPurchasedDonate().getOrDefault(NewYearPlayer.GIFT_STORAGE_DONATE_ID, 0) > 0) {
            return PurchaseStatus.denied("Расширение хранилища уже куплено");
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
        stationService.refreshViews(player);
    }
}

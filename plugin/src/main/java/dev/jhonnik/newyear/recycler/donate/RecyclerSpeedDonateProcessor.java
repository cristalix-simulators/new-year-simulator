package dev.jhonnik.newyear.recycler.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class RecyclerSpeedDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final PerkService perkService;
    private final RecyclerService recyclerService;

    public RecyclerSpeedDonateProcessor(PerkService perkService, RecyclerService recyclerService) {
        this.perkService = perkService;
        this.recyclerService = recyclerService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return RecyclerService.SPEED_DONATE_ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.COMMON_ONLY_ONE_UPGRADE);
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.RECYCLER_RECYCLER_SPEED_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
        recyclerService.refresh(player, RecyclerService.Station.FLOWERS);
        recyclerService.refresh(player, RecyclerService.Station.WOOD);
    }
}

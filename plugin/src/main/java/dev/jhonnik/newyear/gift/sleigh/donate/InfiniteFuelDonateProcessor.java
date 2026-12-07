package dev.jhonnik.newyear.gift.sleigh.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class InfiniteFuelDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {
    public static final String ID = "infinite-sleigh-fuel";
    private final PerkService perkService;
    private final SleighService sleighService;

    public InfiniteFuelDonateProcessor(PerkService perkService, SleighService sleighService) {
        this.perkService = perkService;
        this.sleighService = sleighService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.COMMON_ONLY_ONE_UPGRADE);
        }
        return player.getPurchasedDonate().getOrDefault(ID, 0) > 0
                ? PurchaseStatus.denied(NewYearI18n.SLEIGH_INFINITE_FUEL_OWNED)
                : PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
        sleighService.refresh(player);
    }
}

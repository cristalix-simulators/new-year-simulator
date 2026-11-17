package dev.jhonnik.newyear.nature.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class NatureRespawnDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "fast-nature-respawn";
    private final PerkService perkService;

    public NatureRespawnDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    public static long getRespawnMillis(NewYearPlayer player, long duration) {
        return Math.max(1L, player.hasPerk(ID) ? duration / 2 + duration % 2 : duration);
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
                ? PurchaseStatus.denied(NewYearI18n.COMMON_NATURE_RESPAWN_OWNED)
                : PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
    }
}

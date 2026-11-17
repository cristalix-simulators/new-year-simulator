package dev.jhonnik.newyear.player.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class InventoryExpansionDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "inventory-donate-slots";
    public static final int BONUS_SLOTS = 100;

    private final PerkService perkService;

    public InventoryExpansionDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.COMMON_ONLY_ONE_EXPANSION);
        }

        if (player.getPurchasedDonate().getOrDefault(ID, 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.PLAYER_INVENTORY_EXPANSION_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
    }
}

package dev.jhonnik.newyear.gift.inventory.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class GiftInventoryDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "gift-inventory-donate-slots";
    public static final int SLOT_MULTIPLIER = 2;
    private final PerkService perkService;

    public GiftInventoryDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_GIFT_INVENTORY_DONATE_PROCESSOR_ONE_PURCHASE_ONLY);
        }

        if (player.getPurchasedDonate().getOrDefault(ID, 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_GIFT_INVENTORY_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
    }
}

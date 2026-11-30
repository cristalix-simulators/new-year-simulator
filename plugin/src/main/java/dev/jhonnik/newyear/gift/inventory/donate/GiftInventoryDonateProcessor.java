package dev.jhonnik.newyear.gift.inventory.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.donate.OneTimePerkDonateProcessor;
import dev.matswuuu.simulator.game.perk.PerkService;

public class GiftInventoryDonateProcessor extends OneTimePerkDonateProcessor {

    public static final String ID = "gift-inventory-donate-slots";
    public static final int SLOT_MULTIPLIER = 2;

    public GiftInventoryDonateProcessor(PerkService perkService) {
        super(perkService, ID,
                NewYearI18n.GIFT_GIFT_INVENTORY_DONATE_PROCESSOR_ONE_PURCHASE_ONLY,
                NewYearI18n.GIFT_GIFT_INVENTORY_DONATE_PROCESSOR_ALREADY_PURCHASED);
    }

}

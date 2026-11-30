package dev.jhonnik.newyear.flower.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.donate.OneTimePerkDonateProcessor;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class FlowerLuckDonateProcessor extends OneTimePerkDonateProcessor {

    public static final String ID = "rare-flower-luck";

    public FlowerLuckDonateProcessor(PerkService perkService) {
        super(perkService, ID,
                NewYearI18n.COMMON_ONLY_ONE_UPGRADE,
                NewYearI18n.FLOWER_LUCK_OWNED);
    }

}

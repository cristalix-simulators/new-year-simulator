package dev.jhonnik.newyear.recycler.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.player.donate.OneTimePerkDonateProcessor;
import dev.matswuuu.simulator.game.perk.PerkService;

public class RecyclerOfflineDonateProcessor extends OneTimePerkDonateProcessor {

    public RecyclerOfflineDonateProcessor(PerkService perkService) {
        super(perkService, RecyclerService.OFFLINE_DONATE_ID,
                NewYearI18n.COMMON_ONLY_ONE_UPGRADE,
                NewYearI18n.RECYCLER_RECYCLER_OFFLINE_DONATE_PROCESSOR_ALREADY_PURCHASED);
    }

}

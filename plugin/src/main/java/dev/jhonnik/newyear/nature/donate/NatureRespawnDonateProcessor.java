package dev.jhonnik.newyear.nature.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.donate.OneTimePerkDonateProcessor;
import dev.matswuuu.simulator.game.perk.PerkService;

public final class NatureRespawnDonateProcessor extends OneTimePerkDonateProcessor {

    public static final String ID = "fast-nature-respawn";

    public static long getRespawnMillis(NewYearPlayer player, long duration) {
        return Math.max(1L, player.hasPerk(ID) ? duration / 2 + duration % 2 : duration);
    }

    public NatureRespawnDonateProcessor(PerkService perkService) {
        super(perkService, ID,
                NewYearI18n.COMMON_ONLY_ONE_UPGRADE,
                NewYearI18n.COMMON_NATURE_RESPAWN_OWNED);
    }

}

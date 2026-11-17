package dev.jhonnik.newyear.elf.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.menu.ElfMenuUpdateService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class ExtraElfSlotDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "extra-elf-slot";

    private final PerkService perkService;
    private final ElfMenuUpdateService menuUpdateService;

    public ExtraElfSlotDonateProcessor(PerkService perkService, ElfMenuUpdateService menuUpdateService) {
        this.perkService = perkService;
        this.menuUpdateService = menuUpdateService;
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
            return PurchaseStatus.denied(NewYearI18n.ELF_EXTRA_ELF_SLOT_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
        menuUpdateService.sendActionResult(
                player,
                true,
                NewYearI18n.ELF_EXTRA_ELF_SLOT_DONATE_PROCESSOR_ACTIVATED
        );
    }
}

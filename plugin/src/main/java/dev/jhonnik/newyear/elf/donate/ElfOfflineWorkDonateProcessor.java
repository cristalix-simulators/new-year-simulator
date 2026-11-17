package dev.jhonnik.newyear.elf.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class ElfOfflineWorkDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final ConfigSupplier<ElfConfig> config;
    private final PerkService perkService;
    private final ElfSimulationService simulationService;

    public ElfOfflineWorkDonateProcessor(
            ConfigSupplier<ElfConfig> config,
            PerkService perkService,
            ElfSimulationService simulationService
    ) {
        this.config = config;
        this.perkService = perkService;
        this.simulationService = simulationService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return config.get().getDonate().getOfflineWorkPerkId().equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.COMMON_ONLY_ONE_UPGRADE);
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.ELF_ELF_OFFLINE_WORK_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        simulationService.process(player, System.currentTimeMillis());
        perkService.initializePerks(player);
    }
}

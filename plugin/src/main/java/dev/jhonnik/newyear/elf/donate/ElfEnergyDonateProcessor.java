package dev.jhonnik.newyear.elf.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.elf.config.ElfDonateConfig;
import dev.jhonnik.newyear.elf.menu.ElfMenuUpdateService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class ElfEnergyDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final ConfigSupplier<ElfConfig> config;
    private final PerkService perkService;
    private final ElfSimulationService simulationService;
    private final ElfMenuUpdateService menuUpdateService;

    public ElfEnergyDonateProcessor(
            ConfigSupplier<ElfConfig> config,
            PerkService perkService,
            ElfSimulationService simulationService,
            ElfMenuUpdateService menuUpdateService
    ) {
        this.config = config;
        this.perkService = perkService;
        this.simulationService = simulationService;
        this.menuUpdateService = menuUpdateService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        ElfDonateConfig donate = config.get().getDonate();

        return purchase.id().equals(donate.getExtraEnergyPerkId())
                || purchase.id().equals(donate.getFastEnergyRecoveryPerkId())
                || purchase.id().equals(donate.getTirelessPerkId());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.COMMON_ONLY_ONE_UPGRADE);
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.ELF_ELF_ENERGY_DONATE_PROCESSOR_ALREADY_PURCHASED);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        simulationService.process(player, System.currentTimeMillis());
        perkService.initializePerks(player);
        if (purchase.id().equals(config.get().getDonate().getTirelessPerkId())) {
            player.getElfWorkforce().setEnergyLocked(false);
        }

        menuUpdateService.sendActionResult(
                player,
                true,
                NewYearI18n.ELF_DONATE_ACTIVE
        );
    }
}

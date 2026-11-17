package dev.jhonnik.newyear.toy.machine.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.toy.machine.ToyMachineService;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

public class ToyMachineDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final ConfigSupplier<ToyMachineConfig> config;
    private final ToyMachineService machineService;
    private final PerkService perkService;

    public ToyMachineDonateProcessor(
            ConfigSupplier<ToyMachineConfig> config,
            ToyMachineService machineService,
            PerkService perkService
    ) {
        this.config = config;
        this.machineService = machineService;
        this.perkService = perkService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return config.get().getToyMachines().stream()
                .anyMatch(machine -> purchase.id().equals(machine.getDonateProductId()));
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.TOY_TOY_MACHINE_DONATE_PROCESSOR_ONE_PURCHASE_ONLY);
        }

        if (player.getPurchasedDonate().getOrDefault(purchase.id(), 0) > 0) {
            return PurchaseStatus.denied(NewYearI18n.TOY_TOY_MACHINE_DONATE_PROCESSOR_ALREADY_AVAILABLE);
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
        machineService.refreshViews(player);
    }
}

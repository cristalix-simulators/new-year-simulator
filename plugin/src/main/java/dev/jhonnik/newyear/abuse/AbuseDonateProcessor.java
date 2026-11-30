package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;

/**
 * Paid roulette: every purchased unit is one spin that starts a random abuse,
 * or waits in the shared queue while another abuse runs or the cooldown lasts.
 */
@Slf4j
public class AbuseDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final ConfigSupplier<AbuseConfig> config;
    private final AbuseClientService abuseService;

    public AbuseDonateProcessor(ConfigSupplier<AbuseConfig> config, AbuseClientService abuseService) {
        this.config = config;
        this.abuseService = abuseService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return config.get().getDonateProductId().equals(purchaseData.id());
    }

    @Override
    public PurchaseStatus canPurchase(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        if (!abuseService.hasRouletteCapacity(purchaseData.count())) {
            return PurchaseStatus.denied(config.get().getQueueFullMessage());
        }
        return PurchaseStatus.allowed();
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        for (int i = 0; i < purchaseData.count(); i++) {
            abuseService.request(AbuseRequestPayload.Action.ROULETTE, null, false, simulatorPlayer.getId())
                    .thenAccept(response -> {
                        if (!"started".equals(response) && !"queued".equals(response)) {
                            log.error("Paid abuse roulette spin was not accepted. playerId={}, response={}",
                                    simulatorPlayer.getId(), response);
                        }
                    })
                    .exceptionally(e -> {
                        log.error("Paid abuse roulette spin failed. playerId={}", simulatorPlayer.getId(), e);
                        return null;
                    });
        }
    }

}

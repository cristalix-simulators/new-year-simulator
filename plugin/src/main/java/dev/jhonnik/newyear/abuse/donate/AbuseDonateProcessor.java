package dev.jhonnik.newyear.abuse.donate;

import dev.jhonnik.newyear.abuse.AbuseRouletteItemService;
import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;

public class AbuseDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final ConfigSupplier<AbuseConfig> config;
    private final AbuseRouletteItemService rouletteItems;

    public AbuseDonateProcessor(ConfigSupplier<AbuseConfig> config, AbuseRouletteItemService rouletteItems) {
        this.config = config;
        this.rouletteItems = rouletteItems;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchaseData) {
        return config.get().getDonateProductId().equals(purchaseData.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchaseData) {
        AbuseConfig current = config.get();
        return current.isEnabled() && !current.getAbuses().isEmpty()
                ? PurchaseStatus.allowed()
                : PurchaseStatus.denied(NewYearI18n.ABUSE_ITEM_UNAVAILABLE);
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchaseData) {
        rouletteItems.give(player, purchaseData.count());
    }
}

package dev.jhonnik.newyear.abuse.donate;

import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

public class AbuseDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final ConfigSupplier<AbuseConfig> config;
    private final NewYearPlayerService playerService;

    public AbuseDonateProcessor(ConfigSupplier<AbuseConfig> config, NewYearPlayerService playerService) {
        this.config = config;
        this.playerService = playerService;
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
        TextureDisplay display = new TextureDisplay();
        display.setPath(config.get().getItemTexture());

        AbuseRouletteItem item = new AbuseRouletteItem();
        item.setDisplay(display);
        item.setQuantity(new BigNumber(purchaseData.count()));
        playerService.addItem(player, item);
    }
}

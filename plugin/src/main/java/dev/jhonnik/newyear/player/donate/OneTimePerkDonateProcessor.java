package dev.jhonnik.newyear.player.donate;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.perk.PerkService;

/**
 * A donate that is bought once and gives a perk: one piece at a time, nothing to buy twice. The perk itself is
 * configured, buying it only asks the perk service to refresh the perks of the player.
 */
public abstract class OneTimePerkDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final PerkService perkService;
    private final String productId;
    private final String onlyOneMessage;
    private final String alreadyOwnedMessage;

    protected OneTimePerkDonateProcessor(
            PerkService perkService,
            String productId,
            String onlyOneMessage,
            String alreadyOwnedMessage
    ) {
        this.perkService = perkService;
        this.productId = productId;
        this.onlyOneMessage = onlyOneMessage;
        this.alreadyOwnedMessage = alreadyOwnedMessage;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return productId.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(onlyOneMessage);
        }
        if (player.getPurchasedDonate().getOrDefault(productId, 0) > 0) {
            return PurchaseStatus.denied(alreadyOwnedMessage);
        }
        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        perkService.initializePerks(player);
    }

}

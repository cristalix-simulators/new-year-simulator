package dev.jhonnik.newyear.gift.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class GiftSackDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    public static final String ID = "gift-sack";
    private static final int GIFT_COUNT = 5;

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final GiftFactory giftFactory;

    public GiftSackDonateProcessor(SimulatorWorldService worldService,
                                   GameObjectService gameObjectService,
                                   GiftFactory giftFactory) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.giftFactory = giftFactory;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return ID.equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_SINGLE_SACK);
        }
        var inventory = player.getInventory();
        if (!inventory.isUnlimitedType(Gift.TYPE)
                && inventory.countItem(Gift.SECTION, Gift.TYPE) + GIFT_COUNT > inventory.getLimit(Gift.TYPE)) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_FIVE_GIFT_SLOTS);
        }
        int level = getGiftLevel(player);
        if (level == 0 || getDefinitions(level).isEmpty()) {
            return PurchaseStatus.denied(NewYearI18n.GIFT_NO_LOCATION_GIFTS);
        }
        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        int level = getGiftLevel(player);
        List<GiftDefinition> definitions = getDefinitions(level);
        if (level == 0 || definitions.isEmpty()) {
            throw new IllegalStateException("No gifts configured for the highest available world");
        }
        List<Gift> gifts = new ArrayList<>(GIFT_COUNT);
        for (int i = 0; i < GIFT_COUNT; i++) {
            GiftDefinition definition = definitions.get(ThreadLocalRandom.current().nextInt(definitions.size()));
            gifts.add(giftFactory.create(definition, level, null));
        }
        // Paid gifts must still be delivered if inventory fills while payment is pending.
        player.getInventory().getItems().putAll(Gift.SECTION, gifts);
    }

    private int getGiftLevel(NewYearPlayer player) {
        return worldService.getWorlds().stream()
                .filter(world -> worldService.isAvailable(player, world))
                .mapToInt(SimulatorWorld::getIndex)
                .max()
                .orElse(-1) + 1;
    }

    private List<GiftDefinition> getDefinitions(int level) {
        return gameObjectService.getAllDefinitions(GiftDefinition.class).stream()
                .filter(definition -> definition.getLevels().stream().anyMatch(entry -> entry.getLevel() == level))
                .toList();
    }
}

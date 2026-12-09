package dev.jhonnik.newyear.gift.sleigh.order;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderCatalog;
import dev.jhonnik.newyear.gift.sleigh.CraftDeliveryState;
import dev.jhonnik.newyear.gift.sleigh.SleighOrderKind;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class SleighOrderService {

    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final GiftOrderCatalog catalog;
    private final NewYearStatService stats;
    private final Map<UUID, Long> lastTicks = new HashMap<>();

    public SleighOrderService(ConfigSupplier<GiftDeliveryConfig> config, GiftOrderCatalog catalog,
                              NewYearStatService stats) {
        this.config = config;
        this.catalog = catalog;
        this.stats = stats;
    }

    /**
     * How fast the order timer of this player runs: the fast orders perk and the sleigh order speed stat both speed
     * it up.
     */
    public double timerRate(NewYearPlayer player) {
        double perk = player.hasPerk(settings().getFastOrdersPerkId()) ? settings().getFastOrdersMultiplier() : 1;
        return perk * stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_ORDER_SPEED);
    }

    /**
     * How many orders the player can hold: the base slots, or the slots of the last bought upgrade.
     */
    public int slots(NewYearPlayer player) {
        List<SleighConfig.SlotUpgrade> upgrades = settings().getSlotUpgrades();
        int bought = Math.min(player.getCraftDelivery().getSlotUpgrades(), upgrades.size());
        return bought == 0 ? settings().getOrderSlots() : upgrades.get(bought - 1).getSlots();
    }

    /**
     * The next slot upgrade of the player, null when the slots are at their maximum.
     */
    public SleighConfig.SlotUpgrade nextSlotUpgrade(NewYearPlayer player) {
        List<SleighConfig.SlotUpgrade> upgrades = settings().getSlotUpgrades();
        int bought = player.getCraftDelivery().getSlotUpgrades();
        return bought < upgrades.size() ? upgrades.get(bought) : null;
    }

    public ModelDisplay giftModel(CraftDeliveryState.Order order) {
        return catalog.giftModel(order.getGiftName());
    }

    /** The model of the toy a named order asks for, null for a regular order. */
    public ModelDisplay toyModel(CraftDeliveryState.Order order) {
        return order.getKind() == SleighOrderKind.NAMED ? catalog.toyModel(order.getToyName()) : null;
    }

    private SleighConfig settings() {
        return config.get().getSleigh();
    }

    public void clear() {
        lastTicks.clear();
    }

    public void disconnect(UUID playerId) {
        lastTicks.remove(playerId);
    }

    private Gift findGift(NewYearPlayer player, UUID giftId) {
        if (giftId == null) {
            return null;
        }
        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> giftId.equals(gift.getId())).findFirst().orElse(null);
    }

    public void tick(NewYearPlayer player, long now) {
        Long previous = lastTicks.put(player.getId(), now);
        CraftDeliveryState state = player.getCraftDelivery();
        if (!state.isTimerInitialized()) {
            state.setRemainingOrderMillis(newDelay());
            state.setTimerInitialized(true);
        }
        // A reserved gift that is gone or no longer fits frees its order.
        state.getOrders().forEach(order -> {
            if (order.getGiftId() == null) {
                return;
            }
            Gift gift = findGift(player, order.getGiftId());
            if (gift == null || !order.matches(gift)) {
                order.setGiftId(null);
            }
        });
        if (previous == null || state.getOrders().size() >= slots(player)) {
            return;
        }
        double speed = timerRate(player);
        state.setRemainingOrderMillis(Math.max(0, state.getRemainingOrderMillis() - (long) (Math.min(1000, now - previous) * speed)));
        if (state.getRemainingOrderMillis() > 0 || player.getCurrentWorld() == null) {
            return;
        }
        CraftDeliveryState.Order order = catalog.choose(player, settings());
        state.setRemainingOrderMillis(newDelay());
        if (order == null) {
            return;
        }
        double multiplier = stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_ORDER_BONUS);
        boolean named = order.getKind() == SleighOrderKind.NAMED;
        order.setCreatedAt(now);
        order.setBonus((named ? settings().getNamedOrderBonus() : settings().getOrderBonus()) * multiplier);
        order.setStarBonus(settings().getStarBonus() * multiplier);
        state.getOrders().add(order);
        if (named) {
            NotificationService.send(player, NewYearI18n.SLEIGH_NEW_NAMED_ORDER, order.getDisplayName(),
                    SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, order.getToyRarity().getTextColor(),
                            order.getToyDisplayName()),
                    Math.round(order.getBonus() * 100));
        } else {
            NotificationService.send(player, NewYearI18n.SLEIGH_NEW_ORDER,
                    order.getDisplayName(), Math.round(order.getBonus() * 100));
        }
    }

    private long newDelay() {
        return ThreadLocalRandom.current().nextLong(settings().getMinimumOrderSeconds(), (long) settings().getMaximumOrderSeconds() + 1) * 1000;
    }
}

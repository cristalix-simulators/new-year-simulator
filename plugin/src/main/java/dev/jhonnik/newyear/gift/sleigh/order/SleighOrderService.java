package dev.jhonnik.newyear.gift.sleigh.order;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderCatalog;
import dev.jhonnik.newyear.gift.sleigh.CraftDeliveryState;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.NotificationService;

import java.util.HashMap;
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
        Long previous = lastTicks.get(player.getId());
        if (previous != null && now - previous < 1000) {
            return;
        }
        lastTicks.put(player.getId(), now);
        CraftDeliveryState state = player.getCraftDelivery();
        if (!state.isTimerInitialized()) {
            state.setRemainingOrderMillis(newDelay());
            state.setTimerInitialized(true);
        }
        state.getOrders().forEach(order -> {
            if (order.getGiftId() != null && findGift(player, order.getGiftId()) == null) {
                order.setGiftId(null);
            }
        });
        if (previous == null || state.getOrders().size() >= settings().getMaximumOrders()) {
            return;
        }
        double speed = timerRate(player);
        state.setRemainingOrderMillis(Math.max(0, state.getRemainingOrderMillis() - (long) (Math.min(1000, now - previous) * speed)));
        if (state.getRemainingOrderMillis() > 0 || player.getCurrentWorld() == null) {
            return;
        }
        Gift template = catalog.choose(player);
        state.setRemainingOrderMillis(newDelay());
        if (template == null) {
            return;
        }
        CraftDeliveryState.Order order = new CraftDeliveryState.Order();
        order.setGiftName(template.getName());
        order.setDisplayName(template.getDisplayName());
        order.setRarity(template.getRarity());
        order.setCreatedAt(now);
        order.setBonus(settings().getOrderBonus() * stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_ORDER_BONUS));
        state.getOrders().add(order);
        NotificationService.send(player, NewYearI18n.SLEIGH_NEW_ORDER,
                order.getDisplayName(), Math.round(order.getBonus() * 100));
    }

    private long newDelay() {
        return ThreadLocalRandom.current().nextLong(settings().getMinimumOrderSeconds(), (long) settings().getMaximumOrderSeconds() + 1) * 1000;
    }
}

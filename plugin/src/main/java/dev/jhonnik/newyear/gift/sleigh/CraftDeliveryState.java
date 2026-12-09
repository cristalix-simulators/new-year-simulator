package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class CraftDeliveryState {

    private List<Order> orders = new ArrayList<>();
    private Map<String, Double> fuelByWorld = new HashMap<>();
    private long remainingOrderMillis;
    private boolean timerInitialized;
    /** How many order slot upgrades the player bought. */
    private int slotUpgrades;
    /** How many levels of the tank upgrade the player bought. */
    private int capacityUpgrades;
    /** How many levels of the fuel use upgrade the player bought. */
    private int efficiencyUpgrades;
    /** How many levels of the speed upgrade the player bought. */
    private int speedUpgrades;
    /** How many levels of the drop zone upgrade the player bought. */
    private int precisionUpgrades;

    public boolean isReserved(UUID giftId) {
        return giftId != null && orders.stream().anyMatch(order -> giftId.equals(order.getGiftId()));
    }

    public Set<UUID> reservedGiftIds() {
        return orders.stream().map(Order::getGiftId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /**
     * Reserves a freshly made gift for an open order it fits. A named order is stricter, so it takes the gift first,
     * then the order on which the gift earns the most stars, then the oldest one.
     */
    public void onCrafted(Gift gift) {
        if (isReserved(gift.getId())) {
            return;
        }
        orders.stream()
                .filter(order -> order.getGiftId() == null && order.getCreatedAt() <= gift.getCreatedAt()
                        && order.matches(gift))
                .min(Comparator.comparing((Order order) -> order.getKind() != SleighOrderKind.NAMED)
                        .thenComparing(Comparator.comparingInt((Order order) -> order.starsMet(gift)).reversed())
                        .thenComparingLong(Order::getCreatedAt))
                .ifPresent(order -> order.setGiftId(gift.getId()));
    }

    @Data
    public static class Order {

        private UUID id = UUID.randomUUID();
        private SleighOrderKind kind = SleighOrderKind.REGULAR;
        private String giftName;
        private String displayName;
        private Rarity rarity;
        /** The toy a named order asks for. */
        private String toyName;
        private String toyDisplayName;
        private Rarity toyRarity;
        /** Star conditions, each absent when null or zero. */
        private Rarity minToyRarity;
        private ToyCondition minCondition;
        private double minWeight;
        private UUID giftId;
        private long createdAt;
        private double bonus;
        private double starBonus;

        /** Whether the gift fulfils the order: its type and rarity and, for a named order, its toy. */
        public boolean matches(Gift gift) {
            return giftName.equals(gift.getName()) && rarity == gift.getRarity()
                    && (kind != SleighOrderKind.NAMED || Objects.equals(toyName, gift.getToyName()));
        }

        public boolean toyRarityMet(Gift gift) {
            return minToyRarity != null && gift.getToyRarity() != null
                    && gift.getToyRarity().ordinal() >= minToyRarity.ordinal();
        }

        public boolean conditionMet(Gift gift) {
            return minCondition != null && gift.getToyCondition() != null
                    && gift.getToyCondition().ordinal() >= minCondition.ordinal();
        }

        public boolean weightMet(Gift gift) {
            return minWeight > 0 && gift.getToyWeight() + 1.0E-9 >= minWeight;
        }

        public int starsMet(Gift gift) {
            return (toyRarityMet(gift) ? 1 : 0) + (conditionMet(gift) ? 1 : 0) + (weightMet(gift) ? 1 : 0);
        }

        /** The extra pay of this order for the gift: the order bonus and the bonus of each met star. */
        public double bonusFor(Gift gift) {
            return bonus + starBonus * starsMet(gift);
        }
    }
}

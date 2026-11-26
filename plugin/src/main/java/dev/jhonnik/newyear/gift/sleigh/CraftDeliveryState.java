package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Data;

import java.util.ArrayList;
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

    public boolean isReserved(UUID giftId) {
        return giftId != null && orders.stream().anyMatch(order -> giftId.equals(order.getGiftId()));
    }

    public Set<UUID> reservedGiftIds() {
        return orders.stream().map(Order::getGiftId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    public void onCrafted(Gift gift) {
        if (isReserved(gift.getId())) {
            return;
        }
        orders.stream().filter(order -> order.getGiftId() == null && order.getCreatedAt() <= gift.getCreatedAt()
                && order.getGiftName().equals(gift.getName()) && order.getRarity() == gift.getRarity())
                .findFirst().ifPresent(order -> order.setGiftId(gift.getId()));
    }

    @Data
    public static class Order {

        private UUID id = UUID.randomUUID();
        private String giftName;
        private String displayName;
        private Rarity rarity;
        private UUID giftId;
        private long createdAt;
        private double bonus;
    }
}

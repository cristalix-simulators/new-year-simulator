package dev.jhonnik.newyear.gift.delivery.order.menu;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
public class DeliveryOrderView {

    private UUID id;

    private Kind kind;
    private Status status;

    private String worldId;
    private String chimneyId;
    private String giftDisplayName;

    private double distance;

    private long remainingMillis;
    private long durationMillis;

    private double minBonus;
    private double maxBonus;

    private long finishedAtMillis;
    private long elapsedMillis;

    private String reward;
    private String extraReward;

    public enum Kind {
        NORMAL,
        URGENT
    }

    public enum Status {
        ACTIVE,
        COMPLETED,
        EXPIRED,
        CANCELLED
    }
}
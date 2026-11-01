package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class DeliveryOrderView {

    private UUID id;

    private Kind kind;
    private Status status;

    private String worldId;
    private String chimneyId;
    private String giftDisplayName;

    private Display giftDisplay;
    private Rarity giftRarity;
    private int giftLevel;
    private String toyName;
    private GiftWrapping wrapping;

    private double distance;

    private int targetX;
    private int targetY;
    private int targetZ;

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

package dev.jhonnik.newyear.gift.delivery.order.menu;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("id")
    private UUID id;

    @SerializedName("kind")
    private Kind kind;
    @SerializedName("status")
    private Status status;

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("chimneyId")
    private String chimneyId;
    @SerializedName("giftDisplayName")
    private String giftDisplayName;

    @SerializedName("giftDisplay")
    private Display giftDisplay;
    @SerializedName("giftRarity")
    private Rarity giftRarity;
    @SerializedName("giftLevel")
    private int giftLevel;
    @SerializedName("toyName")
    private String toyName;

    @SerializedName("distance")
    private double distance;

    @SerializedName("targetX")
    private int targetX;
    @SerializedName("targetY")
    private int targetY;
    @SerializedName("targetZ")
    private int targetZ;

    @SerializedName("remainingMillis")
    private long remainingMillis;
    @SerializedName("durationMillis")
    private long durationMillis;

    @SerializedName("minBonus")
    private double minBonus;
    @SerializedName("maxBonus")
    private double maxBonus;

    @SerializedName("finishedAtMillis")
    private long finishedAtMillis;
    @SerializedName("elapsedMillis")
    private long elapsedMillis;

    @SerializedName("reward")
    private String reward;
    @SerializedName("extraReward")
    private String extraReward;

    public enum Kind {
        @SerializedName("NORMAL") NORMAL,
        @SerializedName("URGENT") URGENT
    }

    public enum Status {
        @SerializedName("ACTIVE") ACTIVE,
        @SerializedName("COMPLETED") COMPLETED,
        @SerializedName("EXPIRED") EXPIRED,
        @SerializedName("CANCELLED") CANCELLED
    }
}

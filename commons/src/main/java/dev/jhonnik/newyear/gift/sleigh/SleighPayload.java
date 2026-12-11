package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SleighPayload {

    public static final String REQUEST = "nye:sleigh-request";
    public static final String UPDATE = "nye:sleigh-update";
    public enum Action {

        @SerializedName("OPEN") OPEN,
        @SerializedName("REFUEL") REFUEL,
        @SerializedName("START") START,
        @SerializedName("HIT") HIT,
        @SerializedName("STOP") STOP,
        @SerializedName("CANCEL_ORDER") CANCEL_ORDER,
        @SerializedName("HAND_IN") HAND_IN,
        @SerializedName("HAND_IN_GIFTS") HAND_IN_GIFTS,
        @SerializedName("UPGRADE") UPGRADE
    }

    @Getter
    @Setter
    public static final class Request {

        @SerializedName("requestId")
        private UUID requestId;

        @SerializedName("sessionId")
        private UUID sessionId;

        @SerializedName("attemptId")
        private UUID attemptId;

        @SerializedName("orderId")
        private UUID orderId;

        @SerializedName("giftIds")
        private List<UUID> giftIds;

        @SerializedName("action")
        private Action action;

        @SerializedName("ordersMode")
        private boolean ordersMode;

        @SerializedName("woodCount")
        private int woodCount;

        @SerializedName("upgrade")
        private SleighUpgradeType upgrade;

        @SerializedName("elapsedMillis")
        private long elapsedMillis;
    }

    @Getter
    @Setter
    @EqualsAndHashCode
    public static final class GiftView {

        @SerializedName("id")
        private UUID id;
        @SerializedName("name")
        private String name;
        @SerializedName("rarity")
        private Rarity rarity;
        @SerializedName("model")
        private ModelDisplay model;
        @SerializedName("payout")
        private BigNumber payout;
        @SerializedName("flightPayout")
        private BigNumber flightPayout;
    }

    @Getter
    @Setter
    public static final class OrderView {

        @SerializedName("id")
        private UUID id;

        @SerializedName("giftName")
        private String giftName;

        @SerializedName("rarity")
        private Rarity rarity;

        @SerializedName("kind")
        private SleighOrderKind kind;

        @SerializedName("giftModel")
        private ModelDisplay giftModel;

        @SerializedName("toyModel")
        private ModelDisplay toyModel;

        /** Null for a regular order. */
        @SerializedName("toyName")
        private String toyName;

        @SerializedName("toyKey")
        private String toyKey;

        @SerializedName("toyRarity")
        private Rarity toyRarity;

        /** Star conditions: null or zero when absent. */
        @SerializedName("minToyRarity")
        private Rarity minToyRarity;

        @SerializedName("minCondition")
        private ToyCondition minCondition;

        @SerializedName("minWeight")
        private double minWeight;

        @SerializedName("ready")
        private boolean ready;

        /** Meaningful only when the order is ready. */
        @SerializedName("toyRarityMet")
        private boolean toyRarityMet;

        @SerializedName("conditionMet")
        private boolean conditionMet;

        @SerializedName("weightMet")
        private boolean weightMet;

        @SerializedName("bonus")
        private double bonus;

        @SerializedName("starBonus")
        private double starBonus;

        /** Null while the order is not ready. */
        @SerializedName("payout")
        private BigNumber payout;
    }

    @Getter
    @Setter
    public static final class View {

        @SerializedName("requestId")
        private UUID requestId;

        @SerializedName("sessionId")
        private UUID sessionId;

        @SerializedName("attemptId")
        private UUID attemptId;

        @SerializedName("revision")
        private long revision;

        @SerializedName("open")
        private boolean open;

        /** False when opened by the orders key away from the sleigh. */
        @SerializedName("delivery")
        private boolean delivery;

        @SerializedName("flying")
        private boolean flying;

        @SerializedName("returning")
        private boolean returning;

        @SerializedName("window")
        private boolean window;

        @SerializedName("flightBonus")
        private double flightBonus;

        @SerializedName("flightBonusPerDelivery")
        private double flightBonusPerDelivery;

        @SerializedName("maximumFlightBonus")
        private double maximumFlightBonus;

        @SerializedName("night")
        private boolean night;

        @SerializedName("guideDepartureAllowed")
        private boolean guideDepartureAllowed;

        @SerializedName("ordersMode")
        private boolean ordersMode;

        @SerializedName("message")
        private String message = "";

        @SerializedName("error")
        private String error = "";

        @SerializedName("giftName")
        private String giftName = "";

        @SerializedName("giftModel")
        private ModelDisplay giftModel;

        @SerializedName("dropTarget")
        private double[] dropTarget;

        @SerializedName("unlimitedFuel")
        private boolean unlimitedFuel;

        @SerializedName("fuel")
        private double fuel;

        @SerializedName("fuelPerMillis")
        private double fuelPerMillis;

        @SerializedName("capacity")
        private double capacity;

        @SerializedName("woodLevel")
        private int woodLevel;

        @SerializedName("maxRefuelWood")
        private int maxRefuelWood = 100;

        @SerializedName("availableWood")
        private BigNumber availableWood;

        @SerializedName("fuelPerWood")
        private double fuelPerWood;

        @SerializedName("nextOrderMillis")
        private long nextOrderMillis;

        @SerializedName("orderTimerRate")
        private double orderTimerRate = 1;

        @SerializedName("from")
        private double[] from;

        @SerializedName("to")
        private double[] to;

        @SerializedName("durationMillis")
        private long durationMillis;

        @SerializedName("elapsedMillis")
        private long elapsedMillis;

        @SerializedName("targetCenter")
        private double targetCenter;

        @SerializedName("targetWidth")
        private double targetWidth;

        @SerializedName("nearStation")
        private boolean nearStation;

        @SerializedName("modelYaw")
        private double modelYaw;

        @SerializedName("riderOffset")
        private double[] riderOffset = {-8, -2, 9};

        @SerializedName("cameraHeight")
        private double cameraHeight;

        @SerializedName("cameraSide")
        private double cameraSide;

        @SerializedName("model")
        private ModelDisplay model;

        @SerializedName("orders")
        private List<OrderView> orders = new ArrayList<>();

        @SerializedName("gifts")
        private List<GiftView> gifts = new ArrayList<>();

        @SerializedName("regularFlightBonus")
        private double regularFlightBonus;

        @SerializedName("handInShare")
        private double handInShare;

        @SerializedName("slots")
        private int slots;

        /** Zero when the slots are at their maximum. */
        @SerializedName("nextSlots")
        private int nextSlots;

        @SerializedName("slotUpgradeCost")
        private BigNumber slotUpgradeCost;

        @SerializedName("slotUpgradeAffordable")
        private boolean slotUpgradeAffordable;

        @SerializedName("upgrades")
        private List<UpgradeView> upgrades = new ArrayList<>();
    }

    /** The bonus is extra fuel for the tank and a share for the others; the cost is null at the maximum. */
    @Getter
    @Setter
    public static final class UpgradeView {

        @SerializedName("type")
        private SleighUpgradeType type;

        @SerializedName("level")
        private int level;

        @SerializedName("maximumLevel")
        private int maximumLevel;

        @SerializedName("current")
        private double current;

        @SerializedName("next")
        private double next;

        @SerializedName("cost")
        private BigNumber cost;

        @SerializedName("affordable")
        private boolean affordable;
    }
}

package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Getter;
import lombok.Setter;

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

        @SerializedName("action")
        private Action action;

        @SerializedName("ordersMode")
        private boolean ordersMode;

        @SerializedName("woodCount")
        private int woodCount;

        /** The upgrade to buy with {@link Action#UPGRADE}. */
        @SerializedName("upgrade")
        private SleighUpgradeType upgrade;

        @SerializedName("elapsedMillis")
        private long elapsedMillis;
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

        /** Previews of the gift and, for a named order, of the toy inside it. */
        @SerializedName("giftModel")
        private ModelDisplay giftModel;

        @SerializedName("toyModel")
        private ModelDisplay toyModel;

        /** The toy a named order asks for, null for a regular one. */
        @SerializedName("toyName")
        private String toyName;

        @SerializedName("toyRarity")
        private Rarity toyRarity;

        /** Star conditions: null or zero when the order has no such star. */
        @SerializedName("minToyRarity")
        private Rarity minToyRarity;

        @SerializedName("minCondition")
        private ToyCondition minCondition;

        @SerializedName("minWeight")
        private double minWeight;

        @SerializedName("ready")
        private boolean ready;

        /** Whether the reserved gift meets each star condition, meaningful only when the order is ready. */
        @SerializedName("toyRarityMet")
        private boolean toyRarityMet;

        @SerializedName("conditionMet")
        private boolean conditionMet;

        @SerializedName("weightMet")
        private boolean weightMet;

        /** The extra pay of the order without stars and the extra pay of each met star. */
        @SerializedName("bonus")
        private double bonus;

        @SerializedName("starBonus")
        private double starBonus;

        /** What handing the order in at the sleigh pays, null while it is not ready. */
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

        /**
         * Whether the opened menu shows the delivery tab. It does when opened at the sleigh, while the orders key
         * shows only the orders.
         */
        @SerializedName("delivery")
        private boolean delivery;

        @SerializedName("flying")
        private boolean flying;

        @SerializedName("returning")
        private boolean returning;

        @SerializedName("window")
        private boolean window;

        /** The extra pay the next successful delivery of this flight earns on top of the order. */
        @SerializedName("flightBonus")
        private double flightBonus;

        /** How the extra pay of a flight with orders grows: by this much for each delivery, up to the maximum. */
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

        @SerializedName("requireNearStation")
        private boolean requireNearStation = true;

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

        @SerializedName("slots")
        private int slots;

        /** The slots after the next upgrade, zero when the slots are at their maximum. */
        @SerializedName("nextSlots")
        private int nextSlots;

        @SerializedName("slotUpgradeCost")
        private BigNumber slotUpgradeCost;

        @SerializedName("slotUpgradeAffordable")
        private boolean slotUpgradeAffordable;

        /** The upgrades of the sleigh itself: tank, fuel use, speed and drop zone. */
        @SerializedName("upgrades")
        private List<UpgradeView> upgrades = new ArrayList<>();
    }

    /**
     * A sleigh upgrade: how many levels are bought, the bonus it gives now and after the next level, and its price.
     * The bonus is extra fuel for the tank and a share for the others: fuel saved, speed added, drop zone widened.
     * The price is null when the upgrade is at its maximum.
     */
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

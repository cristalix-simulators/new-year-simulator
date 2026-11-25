package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;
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
        @SerializedName("REFRESH") REFRESH,
        @SerializedName("REFUEL") REFUEL,
        @SerializedName("START") START,
        @SerializedName("HIT") HIT,
        @SerializedName("STOP") STOP,
        @SerializedName("CANCEL_ORDER") CANCEL_ORDER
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

        @SerializedName("ready")
        private boolean ready;

        @SerializedName("bonus")
        private double bonus;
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

        @SerializedName("flying")
        private boolean flying;

        @SerializedName("returning")
        private boolean returning;

        @SerializedName("window")
        private boolean window;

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

        @SerializedName("deliveryReward")
        private String deliveryReward = "";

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

        @SerializedName("station")
        private double[] station;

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

        @SerializedName("stationModel")
        private ModelDisplay stationModel;

        @SerializedName("orders")
        private List<OrderView> orders = new ArrayList<>();
    }
}

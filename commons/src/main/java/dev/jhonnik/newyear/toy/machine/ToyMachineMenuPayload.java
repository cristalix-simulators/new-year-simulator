package dev.jhonnik.newyear.toy.machine;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;
import dev.matswuuu.simulator.rare.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ToyMachineMenuPayload {

    public static final String OPEN = "nye:toy-m-open";
    public static final String UPDATE = "nye:toy-m-update";
    public static final String ACTION = "nye:toy-m-action";

    private ToyMachineMenuPayload() {
    }

    public enum Action {
        @SerializedName("TAKE") TAKE,
        @SerializedName("FREE_SPIN") FREE_SPIN,
        @SerializedName("SET_BANNED") SET_BANNED,
        @SerializedName("CLOSE") CLOSE
    }

    @Data
    public static class Request {
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("action")
        private Action action;
        @SerializedName("revision")
        private int revision;

        @SerializedName("amount")
        private int amount = 1;

        @SerializedName("unitPrice")
        private BigNumber unitPrice;

        @SerializedName("toyName")
        private String toyName;
        @SerializedName("banned")
        private boolean banned;
    }

    @Data
    public static class Slot {
        @SerializedName("rarity")
        private Rarity rarity;
        @SerializedName("chance")
        private double chance;
        @SerializedName("index")
        private int index;
        @SerializedName("name")
        private String name;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("display")
        private ModelDisplay display;
        @SerializedName("banned")
        private boolean banned;
    }

    @Data
    public static class View {
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("requestId")
        private UUID requestId;

        @SerializedName("title")
        private String title;
        @SerializedName("revision")
        private int revision;

        @SerializedName("banEnabled")
        private boolean banEnabled;

        @SerializedName("slots")
        private List<Slot> slots = new ArrayList<>();

        @SerializedName("money")
        private BigNumber money;
        @SerializedName("toyPrice")
        private BigNumber toyPrice;
        @SerializedName("freeToySlots")
        private int freeToySlots;
        @SerializedName("balances")
        private List<GameResource> balances = new ArrayList<>();

        @SerializedName("animationMillis")
        private long animationMillis;
        @SerializedName("busyRemainingMillis")
        private long busyRemainingMillis;
        @SerializedName("freeSpinRemainingMillis")
        private long freeSpinRemainingMillis;

        @SerializedName("error")
        private String error;

        @SerializedName("results")
        private List<Toy> results = new ArrayList<>();
        @SerializedName("skippedCount")
        private int skippedCount;
        @SerializedName("claimedSlots")
        private List<Integer> claimedSlots = new ArrayList<>();
    }
}

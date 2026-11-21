package dev.jhonnik.newyear.patron;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

public final class PatronPayload {

    public static final String REQUEST_CHANNEL = "nye:patron-request";
    public static final String STATE_CHANNEL = "nye:patron-state";
    public static final String PODIUM_CHANNEL = "nye:patron-podiums";

    private PatronPayload() {
    }

    public enum Action {
        @SerializedName("REFRESH") REFRESH,
        @SerializedName("ROLL") ROLL,
        @SerializedName("EQUIP") EQUIP,
        @SerializedName("UNEQUIP") UNEQUIP,
        @SerializedName("OPEN_PODIUM") OPEN_PODIUM
    }

    @Getter
    @Setter
    public static class Request {
        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("revision")
        private long revision;
        @SerializedName("action")
        private Action action;
        @SerializedName("slot")
        private int slot;
        @SerializedName("patronId")
        private String patronId;
    }

    @Getter
    @Setter
    public static class State {
        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("openMenu")
        private boolean openMenu;
        @SerializedName("error")
        private String error;
        @SerializedName("previewId")
        private String previewId;
        @SerializedName("selectedSlot")
        private Integer selectedSlot;

        @SerializedName("revision")
        private long revision;
        @SerializedName("keys")
        private long keys;
        @SerializedName("fragments")
        private int fragments;
        @SerializedName("fragmentsPerKey")
        private int fragmentsPerKey;

        @SerializedName("patrons")
        private List<Patron> patrons = new ArrayList<>();
        @SerializedName("owned")
        private Set<String> owned = new HashSet<>();
        @SerializedName("equipped")
        private Map<Integer, String> equipped = new LinkedHashMap<>();
        @SerializedName("unlockedSlots")
        private Set<Integer> unlockedSlots = new HashSet<>();
        @SerializedName("activeStats")
        private List<String> activeStats = new ArrayList<>();

        @SerializedName("winnerId")
        private String winnerId;
        @SerializedName("duplicate")
        private boolean duplicate;

        @SerializedName("awardedFragments")
        private int awardedFragments;
        @SerializedName("createdKeys")
        private long createdKeys;
        @SerializedName("rollMillis")
        private long rollMillis;
    }

    @Data
    public static class Patron {
        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("rarity")
        private String rarity;
        @SerializedName("chance")
        private double chance;
        @SerializedName("display")
        private ModelDisplay display;
        @SerializedName("stats")
        private List<String> stats = new ArrayList<>();
    }

    @Data
    public static class Podiums {
        @SerializedName("podiums")
        private List<Podium> podiums = new ArrayList<>();
        @SerializedName("emptyDisplays")
        private List<ModelDisplay> emptyDisplays = new ArrayList<>();
    }

    @Data
    public static class Podium {
        @SerializedName("slot")
        private int slot;
        @SerializedName("patronId")
        private String patronId;

        @SerializedName("empty")
        private boolean empty;
        @SerializedName("unlocked")
        private boolean unlocked;

        @SerializedName("displayName")
        private String displayName;
        @SerializedName("rarity")
        private String rarity;
        @SerializedName("stats")
        private List<String> stats = new ArrayList<>();

        @SerializedName("display")
        private ModelDisplay display;

        @SerializedName("x")
        private double x;
        @SerializedName("y")
        private double y;
        @SerializedName("z")
        private double z;
        @SerializedName("yaw")
        private double yaw;
    }
}

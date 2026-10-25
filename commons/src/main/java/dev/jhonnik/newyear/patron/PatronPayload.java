package dev.jhonnik.newyear.patron;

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
        REFRESH,
        ROLL,
        EQUIP,
        UNEQUIP,
        OPEN_PODIUM
    }

    @Getter
    @Setter
    public static class Request {
        private UUID requestId;
        private UUID sessionId;
        private long revision;
        private Action action;
        private int slot;
        private String patronId;
    }

    @Getter
    @Setter
    public static class State {
        private UUID requestId;
        private UUID sessionId;
        private boolean openMenu;
        private String error;
        private String previewId;
        private Integer selectedSlot;

        private long revision;
        private long keys;
        private int fragments;
        private int fragmentsPerKey;

        private List<Patron> patrons = new ArrayList<>();
        private Set<String> owned = new HashSet<>();
        private Map<Integer, String> equipped = new LinkedHashMap<>();
        private Set<Integer> unlockedSlots = new HashSet<>();
        private List<String> activeStats = new ArrayList<>();

        private String winnerId;
        private boolean duplicate;
        private long createdKeys;
        private long rollMillis;
    }

    @Data
    public static class Patron {
        private String id;
        private String displayName;
        private String rarity;
        private double chance;
        private ModelDisplay display;
        private List<String> stats = new ArrayList<>();
    }

    @Data
    public static class Podiums {
        private List<Podium> podiums = new ArrayList<>();
        private List<ModelDisplay> emptyDisplays = new ArrayList<>();
    }

    @Data
    public static class Podium {
        private int slot;
        private String patronId;

        private boolean empty;
        private boolean unlocked;

        private String displayName;
        private String rarity;
        private List<String> stats = new ArrayList<>();

        private ModelDisplay display;

        private double x;
        private double y;
        private double z;
        private double yaw;
    }
}
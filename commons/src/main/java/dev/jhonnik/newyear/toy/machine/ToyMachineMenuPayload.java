package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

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
        TAKE,
        CLOSE
    }

    @Data
    public static class Request {
        private UUID sessionId;
        private UUID requestId;
        private Action action;
        private int revision;

        private int amount = 1;

        private BigNumber unitPrice;
    }

    @Data
    public static class Slot {
        private int index;
        private String name;
        private String displayName;
        private ModelDisplay display;
    }

    @Data
    public static class View {
        private UUID sessionId;
        private UUID requestId;

        private String title;
        private int revision;

        private List<Slot> slots = new ArrayList<>();

        private BigNumber money;
        private BigNumber toyPrice;
        private List<GameResource> balances = new ArrayList<>();

        private long animationMillis;
        private long busyRemainingMillis;

        private String error;

        private List<Toy> results = new ArrayList<>();
        private List<Integer> claimedSlots = new ArrayList<>();
    }
}

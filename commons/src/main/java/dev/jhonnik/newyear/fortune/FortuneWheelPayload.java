package dev.jhonnik.newyear.fortune;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
public class FortuneWheelPayload {

    public static final String REQUEST_CHANNEL = "nye:wheel-request";
    public static final String CHANNEL = "nye:wheel";

    private UUID requestId;
    private String wheelId;
    private String title;

    private long serverTime;
    private long nextAvailableAt;
    private long durationMillis;

    private List<Section> sections = new ArrayList<>();

    private String winnerId;
    private String error;

    public enum Action {
        STATE,
        SPIN
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        private UUID requestId;
        private String wheelId;
        private Action action;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Section {

        private String id;
        private String title;
        private Display display;
        private int weight;
    }
}
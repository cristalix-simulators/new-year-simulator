package dev.jhonnik.newyear.fortune;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class FortuneWheelPayload {

    public static final String REQUEST_CHANNEL = "nye:wheel-request";
    public static final String CHANNEL = "nye:wheel";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("wheelId")
    private String wheelId;
    @SerializedName("title")
    private String title;

    @SerializedName("serverTime")
    private long serverTime;
    @SerializedName("nextAvailableAt")
    private long nextAvailableAt;
    @SerializedName("durationMillis")
    private long durationMillis;

    @SerializedName("sections")
    private List<Section> sections = new ArrayList<>();

    @SerializedName("winnerId")
    private String winnerId;
    @SerializedName("error")
    private String error;

    public enum Action {
        @SerializedName("STATE") STATE,
        @SerializedName("SPIN") SPIN
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("wheelId")
        private String wheelId;
        @SerializedName("action")
        private Action action;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Section {

        @SerializedName("id")
        private String id;
        @SerializedName("title")
        private String title;
        @SerializedName("display")
        private Display display;
        @SerializedName("weight")
        private int weight;
    }
}
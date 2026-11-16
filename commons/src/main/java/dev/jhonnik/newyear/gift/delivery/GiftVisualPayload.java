package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftVisualPayload {
    public static final String CHANNEL = NewYearChannel.CHANNEL_G_VISUALS;
    @SerializedName("players")
    private List<View> players;

    @Data
    @NoArgsConstructor
    public static class View {
        @SerializedName("playerId")
        private UUID playerId;
        @SerializedName("entityId")
        private int entityId;
        @SerializedName("display")
        private ModelDisplay display;
        @SerializedName("charge")
        private double charge;
        @SerializedName("attemptId")
        private UUID attemptId;
        @SerializedName("flightTicks")
        private double flightTicks;
        @SerializedName("settings")
        private GiftThrowSettings settings;
        @SerializedName("power")
        private double power;
        @SerializedName("x")
        private double x;
        @SerializedName("y")
        private double y;
        @SerializedName("z")
        private double z;
        @SerializedName("velocityX")
        private double velocityX;
        @SerializedName("velocityY")
        private double velocityY;
        @SerializedName("velocityZ")
        private double velocityZ;
    }
}

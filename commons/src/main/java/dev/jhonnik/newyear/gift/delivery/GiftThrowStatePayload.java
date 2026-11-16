package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.Gift;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftThrowStatePayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_G_THROW_STATE;

    @SerializedName("attemptId")
    private UUID attemptId;
    @SerializedName("state")
    private State state;
    @SerializedName("message")
    private String message = "";

    @SerializedName("gift")
    private Gift gift;
    @SerializedName("settings")
    private GiftThrowSettings settings;
    @SerializedName("targets")
    private List<GiftThrowTarget> targets = new ArrayList<>();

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

    public enum State {
        @SerializedName("CHARGING") CHARGING,
        @SerializedName("FLYING") FLYING,
        @SerializedName("CANCELLED") CANCELLED,
        @SerializedName("REJECTED") REJECTED
    }
}

package dev.jhonnik.newyear.gift.delivery;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowResultPayload {

    public static final String CHANNEL = "sim:g-throw-result";

    @SerializedName("attemptId")
    private UUID attemptId;
    @SerializedName("result")
    private Result result;

    @SerializedName("combo")
    private int combo;
    @SerializedName("comboBonus")
    private double comboBonus;
    @SerializedName("reward")
    private String reward;

    @SerializedName("x")
    private double x;
    @SerializedName("y")
    private double y;
    @SerializedName("z")
    private double z;

    public enum Result {
        @SerializedName("HIT") HIT,
        @SerializedName("PERFECT") PERFECT,
        @SerializedName("MISS") MISS,
        @SerializedName("CANCELLED") CANCELLED
    }
}
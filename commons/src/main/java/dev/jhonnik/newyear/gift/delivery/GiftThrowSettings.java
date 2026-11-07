package dev.jhonnik.newyear.gift.delivery;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowSettings {

    @SerializedName("chargeTicks")
    private int chargeTicks;
    @SerializedName("minSpeed")
    private double minSpeed;
    @SerializedName("maxSpeed")
    private double maxSpeed;
    @SerializedName("gravity")
    private double gravity;
    @SerializedName("maxFlightTicks")
    private int maxFlightTicks;
}
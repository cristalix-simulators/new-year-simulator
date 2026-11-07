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
public class GiftThrowTarget {

    @SerializedName("x")
    private double x;
    @SerializedName("y")
    private double y;
    @SerializedName("z")
    private double z;

    @SerializedName("hitRadius")
    private double hitRadius;
    @SerializedName("perfectRadius")
    private double perfectRadius;
}
package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;

public enum SleighUpgradeType {

    @SerializedName("SLOTS") SLOTS,
    @SerializedName("CAPACITY") CAPACITY,
    @SerializedName("EFFICIENCY") EFFICIENCY,
    @SerializedName("SPEED") SPEED,
    @SerializedName("PRECISION") PRECISION
}

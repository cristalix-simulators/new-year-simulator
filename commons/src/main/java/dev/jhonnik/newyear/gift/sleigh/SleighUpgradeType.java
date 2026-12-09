package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;

/**
 * What a sleigh upgrade improves: the order slots, the size of the fuel tank, how little fuel a flight takes, how
 * fast the sleigh flies or how wide the drop zone over a chimney is.
 */
public enum SleighUpgradeType {

    @SerializedName("SLOTS") SLOTS,
    @SerializedName("CAPACITY") CAPACITY,
    @SerializedName("EFFICIENCY") EFFICIENCY,
    @SerializedName("SPEED") SPEED,
    @SerializedName("PRECISION") PRECISION
}

package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;

/**
 * What an order asks for. A regular order asks for a gift of a rarity, a named one also for a toy inside it.
 */
public enum SleighOrderKind {

    @SerializedName("REGULAR") REGULAR,
    @SerializedName("NAMED") NAMED
}

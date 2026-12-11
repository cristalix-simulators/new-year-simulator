package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;

/** A named order also asks for a specific toy inside the gift. */
public enum SleighOrderKind {

    @SerializedName("REGULAR") REGULAR,
    @SerializedName("NAMED") NAMED
}

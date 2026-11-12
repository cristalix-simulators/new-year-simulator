package dev.jhonnik.newyear.elf;

import com.google.gson.annotations.SerializedName;

public enum ElfStatus {
    @SerializedName("IDLE") IDLE,
    @SerializedName("MOVING_TO_WORK") MOVING_TO_WORK,
    @SerializedName("WORKING") WORKING,
    @SerializedName("MOVING_TO_DELIVERY") MOVING_TO_DELIVERY,
    @SerializedName("DELIVERING") DELIVERING,
    @SerializedName("WAITING_FOR_ENERGY") WAITING_FOR_ENERGY,
    @SerializedName("WAITING_FOR_MATERIALS") WAITING_FOR_MATERIALS,
    @SerializedName("INVENTORY_FULL") INVENTORY_FULL,
    @SerializedName("PAUSED") PAUSED,
    @SerializedName("UNAVAILABLE") UNAVAILABLE
}

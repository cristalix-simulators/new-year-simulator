package dev.jhonnik.newyear.elf;

import com.google.gson.annotations.SerializedName;

public enum ElfUpgradeType {
    @SerializedName("EFFICIENCY") EFFICIENCY,
    @SerializedName("SPEED") SPEED,
    @SerializedName("CAPACITY") CAPACITY,
    @SerializedName("DELIVERY_SPEED") DELIVERY_SPEED,
    @SerializedName("ENERGY_EFFICIENCY") ENERGY_EFFICIENCY
}

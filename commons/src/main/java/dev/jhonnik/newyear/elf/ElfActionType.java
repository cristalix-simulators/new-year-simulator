package dev.jhonnik.newyear.elf;

import com.google.gson.annotations.SerializedName;

public enum ElfActionType {
    @SerializedName("TO_WORK") TO_WORK,
    @SerializedName("WORK") WORK,
    @SerializedName("TO_DELIVERY") TO_DELIVERY,
    @SerializedName("DELIVERY") DELIVERY
}
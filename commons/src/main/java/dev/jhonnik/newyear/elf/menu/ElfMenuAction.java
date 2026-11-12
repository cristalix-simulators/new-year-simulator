package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;

public enum ElfMenuAction {
    @SerializedName("CLOSE") CLOSE,
    @SerializedName("PURCHASE_ELF") PURCHASE_ELF,
    @SerializedName("PURCHASE_SLOT") PURCHASE_SLOT,
    @SerializedName("UPGRADE") UPGRADE,
    @SerializedName("SET_PAUSED") SET_PAUSED,
    @SerializedName("SET_GIFT_SETTINGS") SET_GIFT_SETTINGS
}

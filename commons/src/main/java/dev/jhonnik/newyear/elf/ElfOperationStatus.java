package dev.jhonnik.newyear.elf;

import com.google.gson.annotations.SerializedName;

public enum ElfOperationStatus {
    @SerializedName("SUCCESS") SUCCESS,
    @SerializedName("INVALID_REQUEST") INVALID_REQUEST,
    @SerializedName("LOCATION_UNAVAILABLE") LOCATION_UNAVAILABLE,
    @SerializedName("SECTION_UNAVAILABLE") SECTION_UNAVAILABLE,
    @SerializedName("SLOT_NOT_FOUND") SLOT_NOT_FOUND,
    @SerializedName("SLOT_UNAVAILABLE") SLOT_UNAVAILABLE,
    @SerializedName("SLOT_REQUIRES_DONATE") SLOT_REQUIRES_DONATE,
    @SerializedName("SLOT_ALREADY_PURCHASED") SLOT_ALREADY_PURCHASED,
    @SerializedName("PREVIOUS_SLOT_LOCKED") PREVIOUS_SLOT_LOCKED,
    @SerializedName("ELF_NOT_FOUND") ELF_NOT_FOUND,
    @SerializedName("ELF_ALREADY_PRESENT") ELF_ALREADY_PRESENT,
    @SerializedName("UPGRADE_MAX_LEVEL") UPGRADE_MAX_LEVEL,
    @SerializedName("NOT_ENOUGH_CURRENCY") NOT_ENOUGH_CURRENCY
}
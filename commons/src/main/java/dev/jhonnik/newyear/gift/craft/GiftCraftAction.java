package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;

public enum GiftCraftAction {
    @SerializedName("CONTINUE") CONTINUE,
    @SerializedName("COMPLETE_WRAPPING_STEP") COMPLETE_WRAPPING_STEP,
    @SerializedName("FINISH") FINISH,
    @SerializedName("CANCEL") CANCEL,
    @SerializedName("RESTART") RESTART
}

package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;

public enum GiftAssemblyStep {
    @SerializedName("PLACE_TOY") PLACE_TOY,
    @SerializedName("FOLD_LEFT") FOLD_LEFT,
    @SerializedName("FOLD_RIGHT") FOLD_RIGHT,
    @SerializedName("FOLD_BACK") FOLD_BACK,
    @SerializedName("FOLD_FRONT") FOLD_FRONT,
    @SerializedName("WRAP_RIBBON") WRAP_RIBBON,
    @SerializedName("TIE_BOW") TIE_BOW,
    @SerializedName("FILL_SACK") FILL_SACK,
    @SerializedName("TIGHTEN_LEFT") TIGHTEN_LEFT,
    @SerializedName("TIGHTEN_RIGHT") TIGHTEN_RIGHT,
    @SerializedName("CROSS_CORDS") CROSS_CORDS,
    @SerializedName("TIE_KNOT") TIE_KNOT,
    @SerializedName("ALIGN_BOX") ALIGN_BOX,
    @SerializedName("PRESS_FORCE") PRESS_FORCE,
    @SerializedName("STAMP") STAMP,
    @SerializedName("WRAP_CENTER") WRAP_CENTER,
    @SerializedName("TWIST_LEFT") TWIST_LEFT,
    @SerializedName("TWIST_RIGHT") TWIST_RIGHT
}

package dev.jhonnik.newyear.santa;

import com.google.gson.annotations.SerializedName;

public enum SantaEventPhase {
    @SerializedName("COLLECTING") COLLECTING,
    @SerializedName("LAUNCHING") LAUNCHING,
    @SerializedName("FLYING") FLYING,
    @SerializedName("COOLDOWN") COOLDOWN
}

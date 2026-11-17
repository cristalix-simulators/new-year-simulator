package dev.jhonnik.newyear.toy;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import com.google.gson.annotations.SerializedName;

public enum ToyCondition {
    @SerializedName("TORN") TORN(NewYearI18n.TOY_TOY_CONDITION_TORN, "§c"),
    @SerializedName("TATTERED") TATTERED(NewYearI18n.TOY_TOY_CONDITION_SHABBY, "§6"),
    @SerializedName("WORN") WORN(NewYearI18n.TOY_TOY_CONDITION_WORN, "§e"),
    @SerializedName("EXCELLENT") EXCELLENT(NewYearI18n.TOY_TOY_CONDITION_EXCELLENT, "§2"),
    @SerializedName("NEW") NEW(NewYearI18n.TOY_TOY_CONDITION_NEW, "§a");

    private final String displayName;
    private final String color;

    ToyCondition(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColor() {
        return color;
    }
}

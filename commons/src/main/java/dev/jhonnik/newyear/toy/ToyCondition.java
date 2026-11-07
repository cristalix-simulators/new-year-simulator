package dev.jhonnik.newyear.toy;

import com.google.gson.annotations.SerializedName;

public enum ToyCondition {
    @SerializedName("TORN") TORN("Порванная", "§c"),
    @SerializedName("TATTERED") TATTERED("Потрепанная", "§6"),
    @SerializedName("WORN") WORN("Поношенная", "§e"),
    @SerializedName("EXCELLENT") EXCELLENT("Отличная", "§2"),
    @SerializedName("NEW") NEW("Новая", "§a");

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

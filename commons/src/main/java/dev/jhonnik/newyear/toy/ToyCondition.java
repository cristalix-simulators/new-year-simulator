package dev.jhonnik.newyear.toy;

public enum ToyCondition {
    TORN("Порванная", "§c"),
    TATTERED("Потрепанная", "§6"),
    WORN("Поношенная", "§e"),
    EXCELLENT("Отличная", "§2"),
    NEW("Новая", "§a");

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

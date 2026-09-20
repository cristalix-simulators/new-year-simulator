package dev.jhonnik.newyear.toy;

public enum ToyCondition {
    TORN("Порванная"),
    TATTERED("Потрепанная"),
    WORN("Поношенная"),
    EXCELLENT("Отличная"),
    NEW("Новая");

    private final String displayName;

    ToyCondition(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

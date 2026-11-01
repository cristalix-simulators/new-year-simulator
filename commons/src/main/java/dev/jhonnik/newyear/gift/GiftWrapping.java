package dev.jhonnik.newyear.gift;

import lombok.Getter;

@Getter
public enum GiftWrapping {
    CLASSIC("Коробка с лентой"),
    SACK("Подарочный мешочек"),
    PRESS("Упаковочный пресс"),
    CANDY("Подарок-конфета"),

    SNOWFLAKES("Снежинки"),
    STARS("Звезды"),
    FIR_TREES("Елочки");

    private final String displayName;

    GiftWrapping(String displayName) {
        this.displayName = displayName;
    }

    public GiftWrapping canonical() {
        return this == SNOWFLAKES || this == STARS || this == FIR_TREES ? CLASSIC : this;
    }

    public static GiftWrapping[] assemblyTypes() {
        return new GiftWrapping[]{
            CLASSIC, SACK, PRESS, CANDY
        };
    }
}

package dev.jhonnik.newyear.gift;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

@Getter
public enum GiftWrapping {
    @SerializedName("CLASSIC") CLASSIC("Коробка с лентой"),
    @SerializedName("SACK") SACK("Подарочный мешочек"),
    @SerializedName("PRESS") PRESS("Упаковочный пресс"),
    @SerializedName("CANDY") CANDY("Подарок-конфета"),

    @SerializedName("SNOWFLAKES") SNOWFLAKES("Снежинки"),
    @SerializedName("STARS") STARS("Звезды"),
    @SerializedName("FIR_TREES") FIR_TREES("Елочки");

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

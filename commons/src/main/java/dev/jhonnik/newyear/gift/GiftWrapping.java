package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import com.google.gson.annotations.SerializedName;
import lombok.Getter;

@Getter
public enum GiftWrapping {
    @SerializedName("CLASSIC") CLASSIC(NewYearI18n.GIFT_GIFT_WRAPPING_RIBBON_BOX),
    @SerializedName("SACK") SACK(NewYearI18n.GIFT_GIFT_WRAPPING_GIFT_POUCH),
    @SerializedName("PRESS") PRESS(NewYearI18n.GIFT_GIFT_WRAPPING_WRAPPING_PRESS),
    @SerializedName("CANDY") CANDY(NewYearI18n.GIFT_GIFT_WRAPPING_CANDY_GIFT),

    @SerializedName("SNOWFLAKES") SNOWFLAKES(NewYearI18n.COMMON_SNOWFLAKES),
    @SerializedName("STARS") STARS(NewYearI18n.GIFT_GIFT_WRAPPING_STARS),
    @SerializedName("FIR_TREES") FIR_TREES(NewYearI18n.GIFT_GIFT_WRAPPING_FIR_TREES);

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

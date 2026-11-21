package dev.jhonnik.newyear.gift;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Data
public class Gift implements IdentifiableGameObject, HasRarity {

    public static final String TYPE = "gift";
    public static final String SECTION = "gifts";

    @SerializedName("id")
    private UUID id;
    @SerializedName("createdAt")
    private long createdAt;

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("display")
    private ModelDisplay display;
    @SerializedName("rarity")
    private Rarity rarity;

    @SerializedName("price")
    private BigNumber price;
    @SerializedName("priceBonus")
    private double priceBonus;
    @SerializedName("level")
    private int level = 1;
    @SerializedName("toyCondition")
    private ToyCondition toyCondition;
    @SerializedName("toyWeight")
    private double toyWeight;
    @SerializedName("toyName")
    private String toyName;
    @SerializedName("toyDisplayName")
    private String toyDisplayName;
    @SerializedName("toyRarity")
    private Rarity toyRarity;
    @SerializedName("wrapping")
    private GiftWrapping wrapping = GiftWrapping.CLASSIC;

    public GiftWrapping getWrapping() {
        return wrapping == null ? GiftWrapping.CLASSIC : wrapping.canonical();
    }

    private void describeContents(List<String> description) {
        if (toyDisplayName != null && !toyDisplayName.trim().isEmpty()) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY, toyDisplayName));
        }
        if (toyRarity != null) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY_RARITY, SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, toyRarity.getTextColor(), toyRarity.getDisplayName())));
        }
        description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_WRAPPING, getWrapping().getDisplayName()));
    }

    public BigNumber getFinalPrice() {
        return price.multiply(1 + priceBonus);
    }

    public String formatPrice() {
        return "\uE03F " + getFinalPrice().getFormatted();
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> description = new ArrayList<>();
        description.addAll(HasRarity.super.getExtraDescription());

        description.add(SimulatorI18n.of(NewYearI18n.COMMON_LEVEL, level));
        describeContents(description);

        if (toyCondition != null) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY_CONDITION, toyCondition.getColor(), toyCondition.getDisplayName()));
        }

        if (toyWeight > 0) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY_WEIGHT, String.format(Locale.US, "%.2f", toyWeight)));
        }

        String finalPrice = formatPrice();
        BigDecimal percent = BigDecimal.valueOf(priceBonus).movePointRight(2)
                .setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        if (percent.signum() == 0) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_GIFT_PRICE, finalPrice));
        } else {
            String bonus = (percent.signum() > 0 ? "+" : "") + percent.toPlainString();
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_PRICE_WITH_BONUS, finalPrice, bonus));
        }

        return description;
    }

    public List<String> getReceiveDescription() {
        List<String> description = new ArrayList<>();

        description.addAll(HasRarity.super.getExtraDescription());
        description.add(SimulatorI18n.of(NewYearI18n.COMMON_LEVEL, level));
        describeContents(description);

        if (toyCondition != null) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY_CONDITION, toyCondition.getColor(), toyCondition.getDisplayName()));
        }

        if (toyWeight > 0) {
            description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_TOY_WEIGHT, String.format(Locale.US, "%.2f", toyWeight)));
        }

        description.add(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_GIFT_PRICE, formatPrice()));

        return description;
    }
}

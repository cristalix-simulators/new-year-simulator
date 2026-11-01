package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Data
public class Gift implements IdentifiableGameObject, HasRarity {

    public static final String TYPE = "gift";
    public static final String SECTION = "gifts";

    private UUID id;

    private String name;
    private String displayName;
    private String description;
    private ModelDisplay display;
    private Rarity rarity;

    private BigNumber price;
    private double priceBonus;
    private int level = 1;
    private ToyCondition toyCondition;
    private double toyWeight;
    private String toyName;
    private String toyDisplayName;
    private Rarity toyRarity;
    private GiftWrapping wrapping = GiftWrapping.CLASSIC;

    public GiftWrapping getWrapping() {
        return wrapping == null ? GiftWrapping.CLASSIC : wrapping.canonical();
    }

    private void describeContents(List<String> description) {
        description.add("Игрушка §f" + (toyDisplayName == null ? "Неизвестна" : toyDisplayName));
        if (toyRarity != null) {
            description.add("Редкость игрушки " + toyRarity.getColoredDisplayName());
        }
        description.add("Упаковка §f" + getWrapping().getDisplayName());
    }

    public BigNumber getFinalPrice() {
        return price.multiply(1 + priceBonus);
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> description = new ArrayList<>();
        description.addAll(HasRarity.super.getExtraDescription());

        description.add("Уровень §a" + level);
        describeContents(description);

        if (toyCondition != null) {
            description.add("Состояние игрушки " + toyCondition.getColor() + toyCondition.getDisplayName());
        }

        if (toyWeight > 0) {
            description.add(String.format(Locale.US, "Вес игрушки §a%.2f кг", toyWeight));
        }

        description.add("Базовая цена §a" + price.getFormatted());
        description.add("Бонус к цене §a+" + (int) (priceBonus * 100) + "%");
        description.add("Итоговая цена §a" + getFinalPrice().getFormatted());

        return description;
    }

    public List<String> getReceiveDescription() {
        List<String> description = new ArrayList<>();

        description.addAll(HasRarity.super.getExtraDescription());
        description.add("Уровень §a" + level);
        describeContents(description);

        if (toyCondition != null) {
            description.add("Состояние игрушки " + toyCondition.getColor() + toyCondition.getDisplayName());
        }

        if (toyWeight > 0) {
            description.add(String.format(Locale.US, "Вес игрушки §a%.2f кг", toyWeight));
        }

        description.add("Цена подарка §a" + getFinalPrice().getFormatted());

        return description;
    }
}

package dev.jhonnik.newyear.gift;

import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class Gift implements IdentifiableGameObject, HasRarity {

    public static final String TYPE = "gift";
    public static final String SECTION = "gifts";

    private UUID id;

    private String name;
    private String displayName;
    private String description;
    private ItemDisplay display;
    private Rarity rarity;

    private BigNumber price;
    private double priceBonus;

    public BigNumber getFinalPrice() {
        return price.copy().multiply(1 + priceBonus);
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> description = new ArrayList<>();
        description.addAll(HasRarity.super.getExtraDescription());
        description.add("Цена §a" + getFinalPrice().getFormatted());
        description.add("Бонус к цене §a+" + (int) (priceBonus * 100) + "%");
        return description;
    }
}

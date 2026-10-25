package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.config.GiftPriceBonusesDefinition;
import dev.jhonnik.newyear.toy.ToyCondition;

public class GiftPriceBonusCalculator {

    private GiftPriceBonusCalculator() {};

    public static double conditionBonus(GiftPriceBonusesDefinition bonuses, ToyCondition condition) {
        return bonuses.getCondition().getOrDefault(condition, 0D);
    }

    public static double weightBonus(GiftPriceBonusesDefinition bonuses, double weight) {
        return Math.max(0, weight) * bonuses.getWeight().getBonusPerKg();
    }

    public static double totalBonus(GiftPriceBonusesDefinition bonuses, ToyCondition condition, double weight) {
        return conditionBonus(bonuses, condition) + weightBonus(bonuses, weight);
    }
}

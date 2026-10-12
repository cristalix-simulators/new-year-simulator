package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.config.GiftLevelDefinition;
import dev.jhonnik.newyear.gift.config.GiftPriceBonusesDefinition;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class GiftFactory implements GameObjectFactory<GiftDefinition, Gift> {

    private final ConfigSupplier<GiftConfig> giftConfig;

    public GiftFactory(ConfigSupplier<GiftConfig> giftConfig) {
        this.giftConfig = giftConfig;
    }

    @Override
    public Class<?> getDefinitionType() {
        return GiftDefinition.class;
    }

    @Override
    public Gift create(GiftDefinition definition) {
        return create(definition, 1, null);
    }

    public Gift create(GiftDefinition definition, int level, Toy toy) {
        GiftLevelDefinition priceRange = definition.requireLevel(level);

        Gift gift = new Gift();
        gift.setId(UUID.randomUUID());
        gift.setName(definition.getName());
        gift.setLevel(level);
        gift.setPrice(randomPrice(priceRange.getMinPrice(), priceRange.getMaxPrice()));

        if (toy != null) {
            gift.setToyCondition(toy.getCondition());
            gift.setToyWeight(toy.getWeight());
            gift.setPriceBonus(calculatePriceBonus(toy));
        } else {
            gift.setPriceBonus(0);
        }

        normalize(definition, gift);
        return gift;
    }

    private double calculatePriceBonus(Toy toy) {
        if (toy == null) {
            return 0;
        }

        GiftPriceBonusesDefinition bonuses = giftConfig.get().getPriceBonuses();

        double conditionBonus = bonuses.getCondition().getOrDefault(toy.getCondition(), 0D);

        double weightBonus = Math.max(0, toy.getWeight()) * bonuses.getWeight().getBonusPerKg();

        return conditionBonus + weightBonus;
    }

    @Override
    public void normalize(GiftDefinition definition, Gift gift) {
        if (!definition.supports(gift)) {
            return;
        }

        gift.setDisplayName(definition.getDisplayName());
        gift.setDescription(definition.getDescription());
        gift.setDisplay(definition.getModelDisplay().copy());
        gift.setRarity(definition.getRarity());
    }

    private BigNumber randomPrice(BigNumber minPrice, BigNumber maxPrice) {
        if (minPrice.greaterThan(maxPrice)) {
            throw new IllegalArgumentException("minPrice cannot be greater than maxPrice");
        }

        if (minPrice.equals(maxPrice)) {
            return minPrice.copy();
        }

        double random = ThreadLocalRandom.current().nextDouble();

        BigNumber difference = maxPrice.copy().subtract(minPrice);

        return minPrice.copy().add(difference.multiply(random));
    }
}

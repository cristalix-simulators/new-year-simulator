package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.config.GiftLevelDefinition;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;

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
        gift.setCreatedAt(System.currentTimeMillis());
        gift.setName(definition.getName());
        gift.setLevel(level);
        gift.setPrice(randomPrice(priceRange.getMinPrice(), priceRange.getMaxPrice()));

        if (toy != null) {
            gift.setToyName(toy.getName());
            gift.setToyDisplayName(toy.getDisplayName());
            gift.setToyRarity(toy.getRarity());
            gift.setToyCondition(toy.getCondition());
            gift.setToyWeight(toy.getWeight());
            gift.setPriceBonus(calculatePriceBonus(toy));
        } else {
            gift.setPriceBonus(0);
        }

        normalize(definition, gift);
        return gift;
    }

    public double calculatePriceBonus(Toy toy) {
        if (toy == null) {
            return 0;
        }

        return GiftPriceBonusCalculator.totalBonus(
                giftConfig.get().getPriceBonuses(),
                toy.getCondition(),
                toy.getWeight()
        );
    }

    @Override
    public void normalize(GiftDefinition definition, Gift gift) {
        if (!definition.supports(gift)) {
            return;
        }

        gift.setDisplayName(definition.getDisplayName());
        gift.setDescription(definition.getDescription());
        ModelDisplay wrappingDisplay =
                giftConfig.get().getWrappingModels().get(gift.getWrapping());
        gift.setDisplay((wrappingDisplay == null ? definition.getModelDisplay() : wrappingDisplay).copy());
        gift.setRarity(definition.getRarity());
    }

    private BigNumber randomPrice(BigNumber minPrice, BigNumber maxPrice) {
        if (minPrice.greaterThan(maxPrice)) {
            throw new IllegalArgumentException("minPrice cannot be greater than maxPrice");
        }

        if (minPrice.equals(maxPrice)) {
            return minPrice;
        }

        double random = ThreadLocalRandom.current().nextDouble();

        BigNumber difference = maxPrice.subtract(minPrice);

        return minPrice.add(difference.multiply(random));
    }
}

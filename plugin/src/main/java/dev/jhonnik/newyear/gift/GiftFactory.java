package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class GiftFactory implements GameObjectFactory<GiftDefinition, Gift> {

    @Override
    public Class<?> getDefinitionType() {
        return GiftDefinition.class;
    }

    @Override
    public Gift create(GiftDefinition definition) {
        Gift gift = new Gift();

        gift.setId(UUID.randomUUID());
        gift.setPrice(randomPrice(definition.getMinPrice(), definition.getMaxPrice()));

        gift.setPriceBonus(0);

        normalize(definition, gift);
        return gift;
    }

    @Override
    public void normalize(GiftDefinition definition, Gift gift) {
        if (!definition.supports(gift)) {
            return;
        }

        gift.setName(definition.getName());
        gift.setDisplayName(definition.getDisplayName());
        gift.setDescription(definition.getDescription());
        gift.setDisplay(definition.getItemDisplay());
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

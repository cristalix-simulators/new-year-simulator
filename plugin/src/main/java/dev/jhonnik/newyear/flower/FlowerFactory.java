package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class FlowerFactory implements GameObjectFactory<FlowerDefinition, Flower> {

    @Override
    public Class<?> getDefinitionType() {
        return FlowerDefinition.class;
    }

    @Override
    public Flower create(FlowerDefinition definition) {
        Flower flower = new Flower();
        flower.setName(definition.getName());
        flower.setQuantity(new BigNumber());
        normalize(definition, flower);
        return flower;
    }

    @Override
    public void normalize(FlowerDefinition definition, Flower flower) {
        if (!definition.supports(flower)) {
            return;
        }
        flower.setDisplayName(definition.getDisplayName());
        flower.setDescription(definition.getDescription());
        flower.setModelDisplay(definition.getModelDisplay());
        flower.setRarity(definition.getRarity());
    }
}

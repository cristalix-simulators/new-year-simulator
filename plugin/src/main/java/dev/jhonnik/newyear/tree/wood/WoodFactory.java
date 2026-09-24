package dev.jhonnik.newyear.tree.wood;

import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.tree.wood.config.WoodDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class WoodFactory implements GameObjectFactory<WoodDefinition, Wood> {

    @Override
    public Class<?> getDefinitionType() {
        return WoodDefinition.class;
    }

    @Override
    public Wood create(WoodDefinition definition) {
        Wood wood = new Wood();

        wood.setName(definition.getName());
        wood.setQuantity(new BigNumber());

        normalize(definition, wood);

        return wood;
    }

    @Override
    public void normalize(WoodDefinition definition, Wood wood) {
        if (!definition.supports(wood)) {
            return;
        }

        wood.setDisplayName(definition.getDisplayName());
        wood.setDescription(definition.getDescription());
        wood.setDisplay(definition.getItemDisplay());
    }
}

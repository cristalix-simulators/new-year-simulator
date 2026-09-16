package dev.jhonnik.newyear.wrappingpaper;

import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class WrappingPaperFactory implements GameObjectFactory<WrappingPaperDefinition, WrappingPaper> {

    @Override
    public Class<?> getDefinitionType() {
        return WrappingPaperDefinition.class;
    }

    @Override
    public WrappingPaper create(WrappingPaperDefinition definition) {
        WrappingPaper wrappingPaper = new WrappingPaper();

        wrappingPaper.setName(definition.getName());
        wrappingPaper.setQuantity(new BigNumber());

        normalize(definition, wrappingPaper);

        return wrappingPaper;
    }

    @Override
    public void normalize(WrappingPaperDefinition definition, WrappingPaper wrappingPaper) {
        if (!definition.supports(wrappingPaper)) return;

        wrappingPaper.setDisplayName(definition.getDisplayName());
        wrappingPaper.setDescription(definition.getDescription());
        wrappingPaper.setDisplay(definition.getItemDisplay());
        wrappingPaper.setRarity(definition.getRarity());
    }
}

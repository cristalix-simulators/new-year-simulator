package dev.jhonnik.newyear.paper;

import dev.jhonnik.newyear.paper.config.PaperDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class PaperFactory implements GameObjectFactory<PaperDefinition, Paper> {

    @Override
    public Class<?> getDefinitionType() {
        return PaperDefinition.class;
    }

    @Override
    public Paper create(PaperDefinition definition) {
        Paper paper = new Paper();

        paper.setName(definition.getName());
        paper.setQuantity(new BigNumber());

        normalize(definition, paper);

        return paper;
    }

    @Override
    public void normalize(PaperDefinition definition, Paper paper) {
        if (!definition.supports(paper)) return;

        paper.setDisplayName(definition.getDisplayName());
        paper.setDescription(definition.getDescription());
        paper.setDisplay(definition.getItemDisplay());
    }
}

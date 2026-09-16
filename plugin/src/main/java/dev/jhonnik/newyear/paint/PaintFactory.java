package dev.jhonnik.newyear.paint;

import dev.jhonnik.newyear.paint.config.PaintDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class PaintFactory implements GameObjectFactory<PaintDefinition, Paint> {

    @Override
    public Class<?> getDefinitionType() {
        return PaintDefinition.class;
    }

    @Override
    public Paint create(PaintDefinition definition) {
        Paint paint = new Paint();

        paint.setName(definition.getName());
        paint.setQuantity(new BigNumber());

        normalize(definition, paint);

        return paint;
    }

    @Override
    public void normalize(PaintDefinition definition, Paint paint) {
        if (!definition.supports(paint)) {
            return;
        }

        paint.setDisplayName(definition.getDisplayName());
        paint.setDescription(definition.getDescription());
        paint.setDisplay(definition.getItemDisplay());
        paint.setRarity(definition.getRarity());
    }
}

package dev.jhonnik.newyear.flower.persistent;

import dev.jhonnik.newyear.flower.Flower;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlowerDocument extends GameObjectDocument<Flower> {

    private BigNumberDocument quantity;
    private int level = 1;

    @Override
    protected Flower read() {
        return new Flower();
    }

    @Override
    protected void write(Flower flower) {
        super.write(flower);
        setQuantity(BigNumberDocument.from(flower.getQuantity()));
        setLevel(flower.getLevel());
    }

    @Override
    protected void bind(Flower flower) {
        flower.setName(getName());
        flower.setQuantity(BigNumberDocument.to(getQuantity()));
        flower.setLevel(Math.max(1, getLevel()));
    }
}

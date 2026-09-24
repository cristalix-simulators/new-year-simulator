package dev.jhonnik.newyear.tree.wood.config.persistent;

import dev.jhonnik.newyear.tree.Wood;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class WoodDocument extends GameObjectDocument<Wood> {

    private BigNumberDocument quantity;
    private int level = 1;

    @Override
    protected Wood read() {
        return new Wood();
    }

    @Override
    protected void write(Wood wood) {
        super.write(wood);

        setQuantity(BigNumberDocument.from(wood.getQuantity()));
        setLevel(wood.getLevel());
    }

    @Override
    protected void bind(Wood wood) {
        wood.setName(getName());
        wood.setQuantity(BigNumberDocument.to(getQuantity()));
        wood.setLevel(Math.max(1, getLevel()));
    }
}
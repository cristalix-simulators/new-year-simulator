package dev.jhonnik.newyear.paint.persistent;

import dev.jhonnik.newyear.paint.Paint;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PaintDocument extends GameObjectDocument<Paint> {

    private BigNumberDocument quantity;
    private int level = 1;

    @Override
    protected Paint read() {
        return new Paint();
    }

    @Override
    protected void write(Paint paint) {
        super.write(paint);

        setQuantity(BigNumberDocument.from(paint.getQuantity()));
        setLevel(paint.getLevel());
    }

    @Override
    protected void bind(Paint paint) {
        paint.setName(getName());
        paint.setQuantity(BigNumberDocument.to(getQuantity()));
        paint.setLevel(Math.max(1, getLevel()));
    }
}
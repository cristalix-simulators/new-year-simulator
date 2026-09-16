package dev.jhonnik.newyear.wrappingpaper.persistent;

import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class WrappingPaperDocument extends GameObjectDocument<WrappingPaper> {

    private BigNumberDocument quantity;

    @Override
    protected WrappingPaper read() {
        return new WrappingPaper();
    }

    @Override
    protected void write(WrappingPaper wrappingPaper) {
        super.write(wrappingPaper);

        setQuantity(BigNumberDocument.from(wrappingPaper.getQuantity()));
    }

    @Override
    protected void bind(WrappingPaper wrappingPaper) {
        wrappingPaper.setName(getName());
        wrappingPaper.setQuantity(BigNumberDocument.to(getQuantity()));
    }
}

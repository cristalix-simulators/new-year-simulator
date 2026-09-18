package dev.jhonnik.newyear.paper.persistent;

import dev.jhonnik.newyear.paper.Paper;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PaperDocument extends GameObjectDocument<Paper> {

    private BigNumberDocument quantity;

    @Override
    protected Paper read() {
        return new Paper();
    }

    @Override
    protected void write(Paper paper) {
        super.write(paper);

        setQuantity(BigNumberDocument.from(paper.getQuantity()));
    }

    @Override
    protected void bind(Paper paper) {
        paper.setName(getName());
        paper.setQuantity(BigNumberDocument.to(getQuantity()));
    }
}

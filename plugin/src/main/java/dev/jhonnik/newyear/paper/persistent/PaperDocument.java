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
    private int level = 1;

    @Override
    protected Paper read() {
        return new Paper();
    }

    @Override
    protected void write(Paper paper) {
        super.write(paper);

        setQuantity(BigNumberDocument.from(paper.getQuantity()));
        setLevel(paper.getLevel());
    }

    @Override
    protected void bind(Paper paper) {
        paper.setName(getName());
        paper.setQuantity(BigNumberDocument.to(getQuantity()));
        paper.setLevel(Math.max(1, getLevel()));
    }
}

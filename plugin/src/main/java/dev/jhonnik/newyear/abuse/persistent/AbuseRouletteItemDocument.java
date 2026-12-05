package dev.jhonnik.newyear.abuse.persistent;

import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AbuseRouletteItemDocument extends GameObjectDocument<AbuseRouletteItem> {

    private BigNumberDocument quantity;
    private String texturePath;

    @Override
    protected AbuseRouletteItem read() {
        return new AbuseRouletteItem();
    }

    @Override
    protected void write(AbuseRouletteItem item) {
        super.write(item);
        setQuantity(BigNumberDocument.from(item.getQuantity()));
        setTexturePath(item.getDisplay().getPath());
    }

    @Override
    protected void bind(AbuseRouletteItem item) {
        TextureDisplay display = new TextureDisplay();
        display.setPath(texturePath);
        item.setDisplay(display);
        item.setQuantity(BigNumberDocument.to(quantity));
    }
}

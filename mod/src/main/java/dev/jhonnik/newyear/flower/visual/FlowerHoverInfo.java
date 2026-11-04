package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class FlowerHoverInfo extends VerticalLayout {

    private static final String ACTION_TEXT = "\uE3FF Удерживайте для добычи";
    private static final String ATTACKING_TEXT = "Идёт добыча...";
    private final Text nameText;
    private final Text actionText;

    public FlowerHoverInfo() {
        nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);

        actionText = new Text(ACTION_TEXT)
                .setOriginAndAlign(Relative.CENTER);

        setInset(14);
        setSpacing(8);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        addChild(nameText, actionText);
    }

    public void update(FlowerVisualData data, boolean attacking) {
        nameText.setValue(data.getRarity().getTextColor() + data.getDisplayName());
        actionText.setValue(attacking ? ATTACKING_TEXT : ACTION_TEXT);
    }

}

package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

final class SleighHoverInfo extends VerticalLayout {

    private final Text action = new Text(NewYearI18n.SLEIGH_OPEN_HINT).setOriginAndAlign(Relative.CENTER);

    SleighHoverInfo() {
        setInset(14);
        setSpacing(8);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setInteractive(false);
        setEnabled(false);
        addChild(new Text(NewYearI18n.SLEIGH_SLEIGH_NAME).setFont(Font.MINECRAFT_FIVE).setScale(1.24)
                .setColor(Palette.WHITE).setOriginAndAlign(Relative.CENTER), action);
    }

}

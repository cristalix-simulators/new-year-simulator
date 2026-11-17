package dev.jhonnik.newyear.santa.visual;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public final class SantaBagHoverInfo extends VerticalLayout {

    private final Text progressText;
    private final Text actionText;

    public SantaBagHoverInfo() {
        Text nameText = new Text(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TITLE)
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);

        progressText = new Text()
                .setScale(1.16)
                .setOriginAndAlign(Relative.CENTER);

        actionText = new Text()
                .setScale(1)
                .setPos(new V3(0, 4))
                .setOriginAndAlign(Relative.CENTER);

        setInset(12);
        setSpacing(6);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        addChild(nameText, progressText, actionText);
    }

    public void update(SantaVisualData data, boolean withinDistance) {
        progressText.setValue(
                SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_BAG_FILL, data.getProgress(), data.getTarget())
        );

        actionText.setValue(withinDistance ? NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TO_OPEN : NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_COME_CLOSER);
    }
}
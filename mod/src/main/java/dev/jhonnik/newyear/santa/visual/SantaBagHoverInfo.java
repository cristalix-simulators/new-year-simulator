package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public final class SantaBagHoverInfo extends VerticalLayout {

    private static final double WIDTH = 260;
    private static final double INSET = 12;
    private static final double CONTENT = WIDTH - INSET * 2;

    private final Text progressText = new Text().setOrigin(Relative.TOP);
    private final ProgressBar progressBar = new ProgressBar()
            .setSize(new V3(CONTENT, 10))
            .setCarveSize(2)
            .setInset(1);
    private final Text actionText = new Text(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TO_OPEN).setOrigin(Relative.TOP);

    public SantaBagHoverInfo() {
        Text icon = new Text("\ue0b5")
                .setScale(1.4)
                .setOrigin(Relative.CENTER)
                .setPos(new V3(14, 14))
                .setInteractive(false);

        Text nameText = new Text(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TITLE)
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.4)
                .setOrigin(Relative.LEFT)
                .setAlign(Relative.LEFT)
                .setPos(new V3(38, 0))
                .setInteractive(false);

        Container header = new Container()
                .setSize(new V3(CONTENT, 28))
                .setInteractive(false)
                .addChild(icon, nameText);

        progressBar.setColor(AbstractMenu.SURFACE_DIM);
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);
        progressBar.setText("");

        Container progressRow = centered(progressText, 16);
        Container actionRow = centered(actionText, 16);

        setInset(INSET);
        setSpacing(8);
        setColor(AbstractMenu.SURFACE_DIM);
        setOutlineColor(AbstractMenu.OUTLINE_SUBTLE);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setInteractive(false);
        setEnabled(false);

        addChild(header, progressRow, progressBar, actionRow);
    }

    private static Container centered(Text text, double height) {
        text.setPos(new V3(CONTENT / 2, 0)).setInteractive(false);
        return new Container()
                .setSize(new V3(CONTENT, height))
                .setInteractive(false)
                .addChild(text);
    }

    public void update(SantaVisualData data) {
        progressText.setValue(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_BAG_FILL, data.getProgress(), data.getTarget()));
        progressBar.setProgressInstant(data.getTarget() <= 0 ? 0
                : Math.max(0, Math.min(1, data.getProgress() / (double) data.getTarget())));
        progressBar.getBar().setColor(data.getProgress() >= data.getTarget() ? Palette.YELLOW_LIGHT : AbstractMenu.SUCCESS);
    }
}

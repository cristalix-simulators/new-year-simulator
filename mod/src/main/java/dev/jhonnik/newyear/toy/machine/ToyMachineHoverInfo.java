package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToyMachineHoverInfo extends VerticalLayout {

    private static final String ACTION_TEXT = NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_OPEN_MACHINE;

    private final Text nameText;
    private final Text stateText;
    private final Text actionText;

    public ToyMachineHoverInfo() {
        nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);

        stateText = new Text()
                .setScale(1.16)
                .setOriginAndAlign(Relative.CENTER);

        actionText = new Text(ACTION_TEXT)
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

        addChild(nameText, stateText, actionText);
    }

    public void update(ToyMachineVisualData data) {
        nameText.setValue(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, "§f", data.getDisplayName()));

        if (data.isPurchaseRequired()) {
            stateText.setValue(NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_ACCESS_NOT_PURCHASED);
            actionText.setValue(NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_BUY_ACCESS);
            return;
        }

        stateText.setValue(NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_RANDOM_TOY_FOR_COINS);

        actionText.setValue(ACTION_TEXT);
    }
}

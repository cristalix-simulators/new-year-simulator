package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.hover.HoverInfo;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.util.TextUtil;

public final class SantaBagHoverInfo extends HoverInfo {

    public SantaBagHoverInfo() {
        setTitle(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TITLE);
        setAction(NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_TO_OPEN);
    }

    public void update(SantaVisualData data) {
        String fill = TextUtil.getLocalizedText(SimulatorI18n.of(
                NewYearI18n.SANTA_SANTA_BAG_HOVER_INFO_BAG_FILL, data.getProgress(), data.getTarget()));
        setDescription(" " + fill);
        setProgress(data.getTarget() <= 0 ? 0
                : Math.max(0, Math.min(1, data.getProgress() / (double) data.getTarget())));
        setProgressColor(data.getProgress() >= data.getTarget() ? Palette.YELLOW_LIGHT : AbstractMenu.SUCCESS);
    }
}

package dev.jhonnik.newyear.flower.visual;

import dev.matswuuu.simulator.element.hover.HoverInfo;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.flower.FlowerVisualData;
import gg.cristalix.enginex.event.tick.PreTransformEvent;

public class FlowerHoverInfo extends HoverInfo {

    private FlowerVisual harvested;

    public FlowerHoverInfo() {
        setProgressText(SimulatorI18n.of(NewYearI18n.FLOWER_FLOWER_HOVER_INFO_HARVESTING));
        registerEvent(PreTransformEvent.class, event -> updateHarvest());
    }

    public void update(FlowerVisual flower, boolean attacking) {
        FlowerVisualData data = flower.getData();
        setTitle(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, data.getRarity().getTextColor(), data.getDisplayName()));
        setAction(attacking ? null : NewYearI18n.FLOWER_FLOWER_HOVER_INFO_HOLD_TO_HARVEST);

        harvested = attacking ? flower : null;
        if (attacking) {
            updateHarvest();
        } else {
            hideProgress();
        }
    }

    private void updateHarvest() {
        if (harvested != null) {
            setProgress(harvested.getHitProgress());
        }
    }

}

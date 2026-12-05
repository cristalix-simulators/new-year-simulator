package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.element.hover.HoverInfo;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;

public class ToyMachineHoverInfo extends HoverInfo {

    public void update(ToyMachineVisualData data) {
        boolean locked = data.isPurchaseRequired();

        setTitle(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, "§f", data.getDisplayName()));
        setDescription(locked
                ? NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_ACCESS_NOT_PURCHASED
                : NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_RANDOM_TOY_FOR_COINS);
        setAction(locked
                ? NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_BUY_ACCESS
                : NewYearI18n.TOY_TOY_MACHINE_HOVER_INFO_OPEN_MACHINE);
    }
}

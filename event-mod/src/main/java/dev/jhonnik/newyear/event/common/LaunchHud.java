package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;

/**
 * The countdown before the start: at the top of the screen, the seconds that are left and a bar that empties with them.
 */
final class LaunchHud {

    private static final double WIDTH = 260;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, ArenaElements.MARGIN);
    private final CountdownBar bar = new CountdownBar(WIDTH);

    void init() {
        VerticalLayout card = ArenaElements.card().setOriginAndAlign(Relative.TOP);
        card.addChild(bar.getElement());
        root.addChild(card);
        root.attach();
    }

    /**
     * @param launching   whether the countdown runs
     * @param millisLeft  the time left
     * @param millisTotal the length of the countdown
     */
    void tick(boolean launching, long millisLeft, long millisTotal) {
        root.setShown(launching);
        if (launching) {
            bar.render(ArenaElements.localize(SimulatorI18n.of(NewYearI18n.ARENA_LAUNCH, (millisLeft + 999) / 1000)),
                    millisTotal <= 0 ? 0 : millisLeft / (double) millisTotal);
        }
    }

}

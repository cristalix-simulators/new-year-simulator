package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The foot of a window with a countdown: the words and under them a thin bar that empties with the time.
 */
final class CountdownBar {

    private static final double TEXT_HEIGHT = 16;

    private final Container element;
    private final ProgressBar bar;
    private final Text text = new Text()
            .setOriginAndAlign(Relative.TOP);

    CountdownBar(double width) {
        bar = ArenaElements.bar(width, AbstractMenu.ACCENT_HOVER);
        bar.setPos(new V3(0, TEXT_HEIGHT + ArenaElements.ROW_GAP * 2));
        element = new Container()
                .setSize(new V3(width, TEXT_HEIGHT + ArenaElements.ROW_GAP * 2 + ArenaElements.BAR_HEIGHT))
                .addChild(text, bar);
    }

    Container getElement() {
        return element;
    }

    /**
     * @param value already translated
     * @param part  the time left, 0 to 1
     */
    void render(String value, double part) {
        text.setValue(value);
        bar.setProgressInstant(Math.max(0, Math.min(1, part)));
    }

}

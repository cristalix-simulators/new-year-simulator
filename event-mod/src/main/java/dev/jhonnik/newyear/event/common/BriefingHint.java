package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.input.Keyboard;

/**
 * What stays on the screen while the briefing is closed: the time until the start with its bar, and the key that opens
 * the briefing again.
 */
final class BriefingHint {

    private static final double WIDTH = 280;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, ArenaElements.MARGIN);
    private final CountdownBar bar = new CountdownBar(WIDTH);
    private final Text label = new Text()
            .setColor(AbstractMenu.TEXT_HOVER);

    void init() {
        Container hint = new Container()
                .setSize(new V3(WIDTH, ArenaElements.KEY_HEIGHT));
        hint.addChild(ArenaElements.keyHint(Keyboard.KEY_TAB, label).setOriginAndAlign(Relative.CENTER));
        VerticalLayout content = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP);
        content.addChild(bar.getElement(), hint);
        root.addChild(ArenaElements.hudCard(content).setOriginAndAlign(Relative.TOP));
        root.attach();
    }

    /**
     * @param shown whether the briefing is closed while it is still on
     * @param timer the words about the time, already translated
     * @param part  the time left, 0 to 1
     */
    void tick(boolean shown, String timer, double part) {
        root.setShown(shown);
        if (shown) {
            bar.render(timer, part);
            label.setValue(ArenaElements.localize(NewYearI18n.ARENA_BRIEFING_OPEN));
        }
    }

}

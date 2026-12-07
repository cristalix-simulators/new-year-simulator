package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;

import java.util.List;

/**
 * The cards at the bottom of the screen: what the player can do and the state of the player. A player who only
 * watches sees why there.
 */
final class AbilityHud {

    private static final int MAINS = 2;
    private static final double MAIN_WIDTH = 392;
    private static final double BOTTOM = -24;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM, 0, BOTTOM);
    private final Meter[] mains = new Meter[MAINS];

    void init() {
        VerticalLayout column = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setOriginAndAlign(Relative.BOTTOM);
        for (int index = 0; index < MAINS; index++) {
            mains[index] = new Meter(MAIN_WIDTH);
            column.addChild(mains[index].getElement());
        }
        root.addChild(column);
        root.attach();
    }

    void render(List<Ability> abilities) {
        int main = 0;
        for (Ability ability : abilities) {
            if (main < MAINS) {
                mains[main++].render(ability);
            }
        }
        while (main < MAINS) {
            mains[main++].render(null);
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

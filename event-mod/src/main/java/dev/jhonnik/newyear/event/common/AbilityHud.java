package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;

import java.util.List;

/**
 * The cards at the bottom of the screen: the buffs in a row and under them what the player can do and the state of the
 * player. A player who only watches sees why there.
 */
final class AbilityHud {

    private static final int BUFFS = 3;
    private static final int MAINS = 2;
    private static final double BUFF_WIDTH = 128;
    private static final double MAIN_WIDTH = BUFF_WIDTH * BUFFS + ArenaElements.ROW_GAP * (BUFFS - 1);
    private static final double BOTTOM = -24;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM, 0, BOTTOM);
    private final Meter[] buffs = new Meter[BUFFS];
    private final Meter[] mains = new Meter[MAINS];

    void init() {
        HorizontalLayout row = new HorizontalLayout()
                .setSpacing(ArenaElements.ROW_GAP);
        for (int index = 0; index < BUFFS; index++) {
            buffs[index] = new Meter(BUFF_WIDTH);
            row.addChild(buffs[index].getElement());
        }
        VerticalLayout column = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setOriginAndAlign(Relative.BOTTOM);
        column.addChild(row);
        for (int index = 0; index < MAINS; index++) {
            mains[index] = new Meter(MAIN_WIDTH);
            column.addChild(mains[index].getElement());
        }
        root.addChild(column);
        root.attach();
    }

    void render(List<Ability> abilities) {
        int buff = 0;
        int main = 0;
        for (Ability ability : abilities) {
            if (ability.isBuff()) {
                if (buff < BUFFS) {
                    buffs[buff++].render(ability);
                }
            } else if (main < MAINS) {
                mains[main++].render(ability);
            }
        }
        while (buff < BUFFS) {
            buffs[buff++].render(null);
        }
        while (main < MAINS) {
            mains[main++].render(null);
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

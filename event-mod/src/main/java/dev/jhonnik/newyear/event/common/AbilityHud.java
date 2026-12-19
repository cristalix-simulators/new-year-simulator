package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

/**
 * The cards at the bottom of the screen: what the player can do and the state of the player. A player who only
 * watches sees why there. The effects of the player stand on the same line, left of the cards, so the cards stay in
 * the middle whatever the number of the effects.
 */
final class AbilityHud {

    private static final int MAINS = 2;
    private static final double MAIN_WIDTH = 392;
    private static final double BOTTOM = -24;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM, 0, BOTTOM);
    private final Container line = new Container()
            .setOriginAndAlign(Relative.BOTTOM);
    private final VerticalLayout column = new VerticalLayout()
            .setSpacing(ArenaElements.ROW_GAP)
            .setOriginAndAlign(Relative.BOTTOM);
    private final Meter[] mains = new Meter[MAINS];

    void init(EffectHud effects) {
        for (int index = 0; index < MAINS; index++) {
            mains[index] = new Meter(MAIN_WIDTH);
            column.addChild(mains[index].getElement());
        }
        effects.getElement()
                .setOrigin(Relative.BOTTOM_RIGHT)
                .setAlign(Relative.BOTTOM_LEFT)
                .setPos(new V3(-ArenaElements.GAP, 0));
        line.addChild(column, effects.getElement());
        root.addChild(line);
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
        if (line.getSizeX() != column.getSizeX() || line.getSizeY() != column.getSizeY()) {
            line.setSize(new V3(column.getSizeX(), column.getSizeY()));
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

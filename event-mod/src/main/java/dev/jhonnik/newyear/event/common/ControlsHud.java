package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * The controls of the game in the middle of the screen, shown only while the key of the guide is held.
 */
final class ControlsHud {

    private static final double MIN_KEYS_WIDTH = 120;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0).overPlayerList();
    private final VerticalLayout card = ArenaElements.card()
            .setOriginAndAlign(Relative.CENTER);

    void init() {
        root.addChild(card);
        root.attach();
    }

    void render(List<ArenaPayload.Control> controls) {
        card.clearChildren();
        Text title = ArenaElements.caption()
                .setColor(AbstractMenu.ACCENT_HOVER);
        title.setValue(ArenaElements.localize(NewYearI18n.ARENA_BRIEFING_CONTROLS));
        card.addChild(new Container()
                .setSize(new V3(title.getSizeX(), ArenaElements.KEY_HEIGHT))
                .addChild(title.setOriginAndAlign(Relative.LEFT)));

        List<HorizontalLayout> keys = new ArrayList<>();
        double keysWidth = MIN_KEYS_WIDTH;
        for (ArenaPayload.Control control : controls) {
            HorizontalLayout layout = ArenaElements.keys(control)
                    .setOriginAndAlign(Relative.LEFT);
            keys.add(layout);
            keysWidth = Math.max(keysWidth, ArenaElements.even(layout.getSizeX() + ArenaElements.GAP));
        }
        for (int index = 0; index < keys.size(); index++) {
            Text text = new Text()
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(keysWidth, 0));
            text.setValue(ArenaElements.localize(controls.get(index).getText()));
            card.addChild(new Container()
                    .setSize(new V3(keysWidth + text.getSizeX(), ArenaElements.KEY_HEIGHT))
                    .addChild(keys.get(index), text));
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

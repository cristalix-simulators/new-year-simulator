package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;

import java.util.List;

/**
 * The controls of the game in the middle of the screen, shown only while the key of the guide is held.
 */
final class ControlsHud {

    private static final double MIN_WIDTH = 260;
    private static final double MAX_WIDTH = 580;
    private static final double LINE_GAP = 8;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0).overPlayerList();
    private final VerticalLayout lines = new VerticalLayout()
            .setSpacing(LINE_GAP)
            .setChildOrigin(Relative.TOP_LEFT);

    void init() {
        root.addChild(ArenaPlate.around(lines, ArenaElements.INSET).setOriginAndAlign(Relative.CENTER));
        root.attach();
    }

    void render(List<ArenaPayload.Control> controls) {
        TitleElement title = AbstractMenu.getTitleElement(NewYearI18n.ARENA_BRIEFING_CONTROLS, MIN_WIDTH);
        lines.clearChildren();
        lines.addChild(title);
        for (ArenaPayload.Control control : controls) {
            HorizontalLayout line = ArenaElements.control(control, MAX_WIDTH);
            lines.addChild(line);
            title.setMaxWidth(Math.max(title.getMaxWidth(), ArenaElements.even(line.getSizeX())));
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

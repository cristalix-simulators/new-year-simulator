package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The keys of the game in the bottom right corner, over the name of the realm. The card is always of one width, long
 * descriptions go on to the next line.
 */
final class ControlsHud {

    private static final double WIDTH = 330;
    private static final double CONTENT_WIDTH = WIDTH - ArenaElements.CARD_INSET * 2;
    private static final double TITLE_HEIGHT = 18;
    private static final double ROW_HEIGHT = 34;
    private static final double ROW_PADDING = 6;
    private static final double ROW_SPACING = 6;
    private static final double BOTTOM = -36;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM_RIGHT, -ArenaElements.MARGIN, BOTTOM);
    private final Text title = ArenaElements.caption()
            .setColor(AbstractMenu.ACCENT_HOVER)
            .setOriginAndAlign(Relative.CENTER);
    private final VerticalLayout card = ArenaElements.card()
            .setSpacing(ROW_SPACING)
            .setOriginAndAlign(Relative.BOTTOM_RIGHT);
    private List<ArenaPayload.Control> shown;

    void init() {
        root.addChild(card);
        root.avoidSocials();
        root.attach();
    }

    void render(List<ArenaPayload.Control> controls) {
        title.setValue(ArenaElements.localize(NewYearI18n.ARENA_BRIEFING_CONTROLS));
        if (Objects.equals(shown, controls)) {
            return;
        }
        shown = controls;
        List<HorizontalLayout> keys = new ArrayList<>();
        double keysWidth = 0;
        for (ArenaPayload.Control control : controls) {
            HorizontalLayout layout = ArenaElements.keys(control)
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(ROW_PADDING, 0));
            keys.add(layout);
            keysWidth = Math.max(keysWidth, ArenaElements.even(layout.getSizeX()));
        }

        card.clearChildren();
        card.addChild(new Container()
                .setSize(new V3(CONTENT_WIDTH, TITLE_HEIGHT))
                .addChild(title));
        double textX = ROW_PADDING + keysWidth + ArenaElements.GAP;
        for (int index = 0; index < controls.size(); index++) {
            Text text = new Text()
                    .setAutoSkip(CONTENT_WIDTH - textX - ROW_PADDING)
                    .setColor(AbstractMenu.TEXT_HOVER)
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(textX, 0));
            text.setValue(ArenaElements.localize(controls.get(index).getText()));
            // A control stands on a plate of its own, so a long description stays with its keys.
            CarvedRectangle row = ArenaElements.plate(CONTENT_WIDTH,
                    Math.max(ROW_HEIGHT, ArenaElements.even(text.getSizeY() + ROW_PADDING * 2)),
                    ArenaElements.SMALL_CARVE, AbstractMenu.SURFACE_DIVIDER);
            row.addChild(keys.get(index), text);
            card.addChild(row);
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

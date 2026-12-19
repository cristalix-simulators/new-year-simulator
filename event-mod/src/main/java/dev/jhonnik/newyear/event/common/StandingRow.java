package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

/**
 * A line of the standings: the place, the player and their number. The own line is the dark one, a
 * player who is out is grey while the game runs.
 */
final class StandingRow {

    static final double HEIGHT = 26;

    static final double PADDING = ArenaElements.CARD_INSET;
    private static final double NAME_X = 36;

    private final CarvedRectangle element;
    private final double width;
    private final Text place = ArenaElements.caption()
            .setOriginAndAlign(Relative.LEFT)
            .setPos(new V3(PADDING, 0));
    private final Text name = new Text()
            .setOriginAndAlign(Relative.LEFT)
            .setPos(new V3(NAME_X, 0));
    private final Text value = ArenaElements.caption()
            .setOriginAndAlign(Relative.RIGHT)
            .setPos(new V3(-PADDING, 0));

    StandingRow(double width) {
        this.width = width;
        this.element = ArenaElements.plate(width, HEIGHT, ArenaElements.SMALL_CARVE, AbstractMenu.SURFACE_DIVIDER);
        element.addChild(place, name, value);
        element.setEnabled(false);
    }

    CarvedRectangle getElement() {
        return element;
    }

    /**
     * @param row    the line, {@code null} hides it
     * @param dimOut whether a player who is out is shown grey; the final results show everybody the same way
     */
    void render(ArenaPayload.Row row, boolean dimOut) {
        element.setEnabled(row != null);
        if (row == null) {
            return;
        }
        element.setColor(row.isOwn() ? Palette.BLACK_62 : AbstractMenu.SURFACE_DIVIDER);
        place.setValue(Integer.toString(row.getPlace()));
        place.setColor(row.getPlace() == 1 ? Palette.YELLOW_LIGHT : AbstractMenu.TEXT_HOVER);
        value.setValue(row.getValue());
        // The name takes what the value leaves. The text of the game is truncated in its own pixels, two units each.
        double room = width - NAME_X - value.getSizeX() - PADDING * 2;
        String shown = TextUtil.truncateMessage(row.getName(), (int) (room / 2), false);
        boolean dim = dimOut && row.isOut();
        name.setValue(dim ? "\u00a78" + shown.replaceAll("\u00a7.", "") : shown);
        value.setColor(dim ? AbstractMenu.TEXT_MUTED : AbstractMenu.TEXT_PRIMARY);
    }

}

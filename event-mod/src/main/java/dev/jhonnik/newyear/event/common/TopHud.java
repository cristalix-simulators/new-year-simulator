package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The cards at the top of the screen: the time left in the accent color and the main number of the game.
 */
final class TopHud {

    static final double HEIGHT = 34;

    private static final double PADDING = 14;
    private static final long HURRY_MILLIS = 30_000;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, ArenaElements.MARGIN);
    private final Container row = new Container()
            .setOriginAndAlign(Relative.TOP);
    private final Text clock = ArenaElements.caption()
            .setOriginAndAlign(Relative.CENTER);
    private final Text headline = ArenaElements.centered();
    private final CarvedRectangle clockPlate =
            ArenaElements.plate(0, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
    private final CarvedRectangle headlinePlate =
            ArenaElements.plate(0, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);

    void init() {
        clockPlate.addChild(clock);
        headlinePlate.addChild(headline);
        row.addChild(clockPlate, headlinePlate);
        root.addChild(row);
        root.attach();
    }

    /**
     * @param millisLeft the time left, 0 while no clock runs
     * @param text       the main number, empty for none
     */
    void render(long millisLeft, String text) {
        boolean timed = millisLeft > 0;
        boolean titled = text != null && !text.isEmpty();
        clockPlate.setEnabled(timed);
        headlinePlate.setEnabled(titled);

        double clockWidth = 0;
        if (timed) {
            clock.setValue(clock(millisLeft));
            clock.setColor(millisLeft <= HURRY_MILLIS ? AbstractMenu.DANGER_HOVER : AbstractMenu.ACCENT_HOVER);
            clockWidth = ArenaElements.even(clock.getSizeX() + PADDING * 2);
            clockPlate.setSize(new V3(clockWidth, HEIGHT));
        }
        double headlineWidth = 0;
        double headlineX = 0;
        if (titled) {
            headline.setValue(ArenaElements.localize(text));
            headlineWidth = ArenaElements.even(headline.getSizeX() + PADDING * 2);
            headlineX = timed ? clockWidth + ArenaElements.ROW_GAP : 0;
            headlinePlate.setSize(new V3(headlineWidth, HEIGHT));
            headlinePlate.setPos(new V3(headlineX, 0));
        }
        row.setSize(new V3(titled ? headlineX + headlineWidth : clockWidth, HEIGHT));
    }

    private static String clock(long millis) {
        long seconds = (millis + 999) / 1000;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}

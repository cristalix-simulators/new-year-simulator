package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.V3;

/**
 * A message of the game: a low dark strip as wide as its words, with a thin line at the bottom that runs out while the
 * message stays. The style is seen in the line and in the accents of the text.
 */
final class Notice {

    private static final double PADDING_X = 10;
    private static final double PADDING_Y = 6;
    private static final double LINE_HEIGHT = 2;

    /**
     * Keeps the place of the strip in the column while the strip slides.
     */
    private final Container slot;
    private final CarvedRectangle strip;
    private final Rectangle line = new Rectangle();
    private final double lineWidth;
    private final long total;
    private final long until;
    private boolean leaving;

    /**
     * @param value    already translated, with the accents in color codes
     * @param style    one of the styles of {@link ArenaPayload}
     * @param maxWidth the widest the strip can be, longer words go on below
     * @param from     where the strip slides from, relative to its place
     */
    Notice(String value, String style, long millis, double maxWidth, V3 from) {
        total = Math.max(1, millis);
        until = System.currentTimeMillis() + total;

        Text text = new Text()
                .setPos(new V3(PADDING_X, PADDING_Y));
        ArenaElements.fit(text, value, maxWidth - PADDING_X * 2);
        double width = ArenaElements.even(text.getSizeX() + PADDING_X * 2);
        double lineY = ArenaElements.even(text.getSizeY() + PADDING_Y * 2);
        double height = lineY + LINE_HEIGHT;

        lineWidth = width - ArenaElements.SMALL_CARVE * 2;
        line.setPos(new V3(ArenaElements.SMALL_CARVE, lineY));
        line.setColor(color(style));
        line.setSize(new V3(lineWidth, LINE_HEIGHT));
        strip = ArenaElements.plate(width, height, ArenaElements.SMALL_CARVE, AbstractMenu.SURFACE_DIM);
        strip.setOutline(0);
        strip.addChild(text, line);
        strip.setAlpha(0);
        slot = new Container()
                .setSize(new V3(width, height))
                .addChild(strip);

        ArenaElements.fade(strip, 1, null);
        ArenaElements.slide(strip, from);
    }

    private static Color color(String style) {
        if (ArenaPayload.STYLE_GOOD.equals(style)) {
            return AbstractMenu.SUCCESS_HOVER;
        }
        return ArenaPayload.STYLE_DANGER.equals(style) ? AbstractMenu.DANGER_HOVER : AbstractMenu.ACCENT_HOVER;
    }

    Container getElement() {
        return slot;
    }

    boolean isLeaving() {
        return leaving;
    }

    boolean isOver(long now) {
        return now >= until;
    }

    void tick(long now) {
        double left = Math.max(0, Math.min(1, (until - now) / (double) total));
        line.setSize(new V3(lineWidth * left, LINE_HEIGHT));
    }

    /**
     * @param gone run when the strip is not seen any more
     */
    void leave(Runnable gone) {
        leaving = true;
        ArenaElements.fade(strip, 0, gone);
    }

}

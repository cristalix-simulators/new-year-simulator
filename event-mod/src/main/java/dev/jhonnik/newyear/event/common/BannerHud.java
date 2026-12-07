package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The messages of the game: small cards one under another below the bar at the top of the screen. A new one comes in
 * at the bottom of the stack and fades when its time is over.
 */
final class BannerHud {

    private static final int SLOTS = 3;
    /**
     * Under the bar of the time at the top, which is {@link TopHud#HEIGHT} high.
     */
    private static final double TOP = ArenaElements.MARGIN + TopHud.HEIGHT + ArenaElements.GAP;
    private static final double MIN_WIDTH = 220;
    private static final double MAX_TEXT_WIDTH = 360;
    private static final double PADDING = 14;
    private static final double EDGE_PADDING = 10;

    private final class Toast {

        private final CarvedRectangle plate =
                ArenaElements.plate(MIN_WIDTH, 0, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
        private final Text text = ArenaElements.centered();
        private long until;
        private boolean closing;

        private Toast() {
            plate.addChild(text);
            plate.setEnabled(false);
        }

        private void show(String value, Color color, long millis) {
            ArenaElements.fit(text, value, MAX_TEXT_WIDTH);
            text.setColor(color);
            plate.setSize(new V3(Math.max(MIN_WIDTH, ArenaElements.even(text.getSizeX() + PADDING * 2)),
                    ArenaElements.even(text.getSizeY() + EDGE_PADDING * 2)));
            until = System.currentTimeMillis() + millis;
            closing = false;
            plate.setEnabled(true);
            ArenaElements.fade(plate, 1, null);
        }

        private void tick(long now) {
            if (!plate.isEnabled() || closing || now < until) {
                return;
            }
            closing = true;
            ArenaElements.fade(plate, 0, () -> {
                if (closing) {
                    plate.setEnabled(false);
                }
            });
        }
    }

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, TOP);
    private final Toast[] toasts = new Toast[SLOTS];

    void init() {
        VerticalLayout column = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setChildOrigin(Relative.TOP)
                .setOriginAndAlign(Relative.TOP);
        for (int index = 0; index < SLOTS; index++) {
            toasts[index] = new Toast();
            column.addChild(toasts[index].plate);
        }
        root.addChild(column);
        root.attach();
        root.setShown(true);
    }

    /**
     * @param text  already translated
     * @param style one of the styles of {@link ArenaPayload}
     */
    void banner(String text, String style, long millis) {
        Toast free = toasts[0];
        for (Toast toast : toasts) {
            if (!toast.plate.isEnabled() || toast.closing) {
                free = toast;
                break;
            }
            if (toast.until < free.until) {
                free = toast;
            }
        }
        free.show(text, color(style), millis);
    }

    private static Color color(String style) {
        if (ArenaPayload.STYLE_GOOD.equals(style)) {
            return AbstractMenu.ACCENT_HOVER;
        }
        return ArenaPayload.STYLE_DANGER.equals(style) ? AbstractMenu.DANGER_HOVER : AbstractMenu.TEXT_PRIMARY;
    }

    void tick() {
        long now = System.currentTimeMillis();
        for (Toast toast : toasts) {
            toast.tick(now);
        }
    }

}

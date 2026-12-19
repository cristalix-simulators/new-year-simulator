package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The short messages about the course of the game, such as its start: under the bar at the top of the screen.
 */
final class BannerHud {

    /**
     * Under the bar of the time at the top, which is {@link TopHud#HEIGHT} high.
     */
    static final double TOP = ArenaElements.CLOCK_BOTTOM + ArenaElements.GAP;
    private static final int LIMIT = 2;
    private static final double MAX_WIDTH = 320;
    private static final double SLIDE = 30;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, TOP);
    private final NoticeColumn notices = new NoticeColumn(LIMIT, MAX_WIDTH, Relative.TOP, new V3(0, -SLIDE));

    void init() {
        root.addChild(notices.getElement().setOriginAndAlign(Relative.TOP));
        root.attach();
        root.setShown(true);
    }

    /**
     * @param text  already translated
     * @param style one of the styles of {@link dev.jhonnik.newyear.event.arena.ArenaPayload}
     */
    void banner(String text, String style, long millis) {
        notices.post(text, style, millis);
    }

    /**
     * @param top where the column of the messages starts, from the top of the screen
     */
    void setTop(double top) {
        if (root.getPosY() != top) {
            root.setPosY(top);
        }
    }

    void tick() {
        notices.tick();
    }

}

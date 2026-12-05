package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The big words in the upper half of the screen: the last seconds before the start, and short messages of the game.
 */
final class BannerHud {

    private static final double BANNER_Y = -120;
    private static final double BANNER_SCALE = 2;
    private static final double BANNER_HEIGHT = 52;
    private static final double PADDING = 24;
    private static final double EDGE_PADDING = 10;
    private static final double MAX_TEXT_WIDTH = 640;
    private static final double COUNT_Y = -80;
    private static final double COUNT_SCALE = 6;
    private static final double CAPTION_Y = -150;

    private final HudAnchor bannerRoot = new HudAnchor(Relative.CENTER, 0, BANNER_Y);
    private final CarvedRectangle plate =
            ArenaElements.plate(0, BANNER_HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
    private final Text banner = ArenaElements.centered()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(BANNER_SCALE);
    private final HudAnchor countRoot = new HudAnchor(Relative.CENTER, 0, 0);
    private final Text count = ArenaElements.centered()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(COUNT_SCALE)
            .setPos(new V3(0, COUNT_Y));
    private final Text caption = ArenaElements.centered()
            .setPos(new V3(0, CAPTION_Y));

    private long bannerUntil;
    private long counted;

    void init() {
        plate.setOriginAndAlign(Relative.CENTER);
        count.setColor(AbstractMenu.ACCENT_HOVER);
        bannerRoot.addChild(plate, banner);
        countRoot.addChild(count, caption);
        bannerRoot.attach();
        countRoot.attach();
    }

    /**
     * @param text  already translated
     * @param style one of the styles of {@link ArenaPayload}
     */
    void banner(String text, String style, long millis) {
        ArenaElements.fit(banner, text, MAX_TEXT_WIDTH / BANNER_SCALE);
        banner.setColor(color(style));
        plate.setSize(new V3(ArenaElements.even(banner.getSizeX() * BANNER_SCALE + PADDING * 2),
                Math.max(BANNER_HEIGHT, ArenaElements.even(banner.getSizeY() * BANNER_SCALE + EDGE_PADDING * 2))));
        bannerUntil = System.currentTimeMillis() + millis;
    }

    private static Color color(String style) {
        if (ArenaPayload.STYLE_GOOD.equals(style)) {
            return AbstractMenu.ACCENT_HOVER;
        }
        return ArenaPayload.STYLE_DANGER.equals(style) ? AbstractMenu.DANGER_HOVER : AbstractMenu.TEXT_PRIMARY;
    }

    /**
     * @param seconds the seconds before the start, 0 for no countdown
     */
    void tick(long seconds) {
        countRoot.setShown(seconds > 0);
        if (seconds > 0 && seconds != counted) {
            // Every new number comes up anew.
            count.setAlpha(0);
            ArenaElements.fade(count, 1, null);
            count.setValue(Long.toString(seconds));
            caption.setValue(ArenaElements.localize(NewYearI18n.ARENA_LAUNCH));
        }
        counted = seconds;
        bannerRoot.setShown(seconds <= 0 && System.currentTimeMillis() < bannerUntil);
    }

}

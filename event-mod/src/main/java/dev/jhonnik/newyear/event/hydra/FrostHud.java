package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The cold of the player: a card at the bottom with the name on the left, the part of the cold on the right and a bar
 * under them that changes color the closer the ice is, with a mark where it turns dangerous. A frozen player sees it
 * run as the way to being set free.
 */
final class FrostHud {

    private static final double BOTTOM = -40;
    private static final double WIDTH = 280;
    private static final double HEIGHT = 46;
    private static final double PADDING = 10;
    private static final double TEXT_Y = 7;
    private static final double BAR_Y = 26;
    private static final double BAR_WIDTH = WIDTH - PADDING * 2;
    private static final double MARK_WIDTH = 2;
    private static final double WARM = 0.5;
    private static final double COLD = 0.8;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM, 0, BOTTOM);
    private final CarvedRectangle card = ArenaElements.plate(WIDTH, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM)
            .setOriginAndAlign(Relative.BOTTOM);
    private final Text title = ArenaElements.caption()
            .setPos(new V3(PADDING, TEXT_Y));
    private final Text value = new Text()
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-PADDING, TEXT_Y));
    private final ProgressBar bar = ArenaElements.bar(BAR_WIDTH, Palette.CYAN_LIGHT);
    private final Rectangle mark = new Rectangle()
            .setColor(AbstractMenu.TEXT_HOVER)
            .setSize(new V3(MARK_WIDTH, ArenaElements.BAR_HEIGHT))
            .setPos(new V3(PADDING + ArenaElements.even(BAR_WIDTH * COLD) - MARK_WIDTH / 2, BAR_Y));

    void init() {
        bar.setPos(new V3(PADDING, BAR_Y));
        title.setColor(AbstractMenu.TEXT_PRIMARY);
        card.addChild(title, value, bar, mark);
        root.addChild(card);
        root.attach();
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

    /**
     * The player is freezing, the bar says how far.
     */
    void freezing(String name, double part) {
        show(name, Math.round(clamp(part) * 100) + "%", part, color(part), true);
    }

    /**
     * The player is an ice block, the bar says how far the team mates got with setting them free.
     */
    void frozen(String name, double revived) {
        show(name, Math.round(clamp(revived) * 100) + "%", revived, Palette.BLUE_LIGHT, false);
    }

    private void show(String name, String shown, double part, Color color, boolean marked) {
        title.setValue(name);
        value.setValue(shown);
        value.setColor(color);
        bar.getBar().setColor(color);
        bar.setProgressInstant(clamp(part));
        mark.setEnabled(marked);
    }

    private static Color color(double part) {
        return part >= COLD ? Palette.WHITE : part >= WARM ? Palette.BLUE_LIGHT : Palette.CYAN_LIGHT;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

}

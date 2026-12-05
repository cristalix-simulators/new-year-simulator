package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * A card with a name on the left, a value on the right and a thin bar under them, so no text lies on a bar. Without a
 * value it is only the name in the middle. A card grows when its words need more room.
 */
final class Meter {

    static final double HEIGHT = 46;

    private static final double PADDING = 10;
    private static final double TEXT_Y = 7;
    private static final double BAR_Y = 26;

    private final double width;
    private final CarvedRectangle element;
    private final ProgressBar bar;
    private final Text title = ArenaElements.caption()
            .setPos(new V3(PADDING, TEXT_Y));
    private final Text value = new Text()
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-PADDING, TEXT_Y));
    private final Text alone = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);

    /**
     * @param width the least width of the card
     */
    Meter(double width) {
        this.width = width;
        bar = ArenaElements.bar(width - PADDING * 2, AbstractMenu.ACCENT);
        bar.setPos(new V3(PADDING, BAR_Y));
        element = ArenaElements.plate(width, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
        element.addChild(title, value, alone, bar);
        element.setEnabled(false);
    }

    CarvedRectangle getElement() {
        return element;
    }

    /**
     * @param ability what to show, {@code null} hides the card
     */
    void render(Ability ability) {
        element.setEnabled(ability != null);
        if (ability == null) {
            return;
        }
        boolean measured = !ability.getValue().isEmpty();
        title.setEnabled(measured);
        value.setEnabled(measured);
        bar.setEnabled(measured);
        alone.setEnabled(!measured);
        if (!measured) {
            alone.setValue(ability.getTitle());
            resize(alone.getSizeX() + PADDING * 2);
            return;
        }
        title.setValue(ability.getTitle());
        value.setValue(ability.getValue());
        resize(title.getSizeX() + value.getSizeX() + PADDING * 3);
        value.setColor(ability.getColor());
        bar.getBar().setColor(ability.getColor());
        bar.setProgressInstant(Math.max(0, Math.min(1, ability.getProgress())));
    }

    private void resize(double needed) {
        double wide = Math.max(width, ArenaElements.even(needed));
        if (wide != element.getSizeX()) {
            element.setSize(new V3(wide, HEIGHT));
            bar.setSize(new V3(wide - PADDING * 2, ArenaElements.BAR_HEIGHT));
        }
    }

}

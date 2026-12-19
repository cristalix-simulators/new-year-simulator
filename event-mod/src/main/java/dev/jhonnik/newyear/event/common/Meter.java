package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * A card with a name on the left, a value on the right and a thin bar under them, so no text lies on a bar. Without a
 * value it is only the name in the middle. A card grows when its words need more room.
 */
final class Meter {

    /**
     * The words keep clear of the ornaments in the corners of the plate.
     */
    private static final double PADDING = 12;
    private static final double TEXT_Y = ArenaElements.CARD_INSET;
    private static final double LINE = 16;
    private static final double BAR_Y = TEXT_Y + LINE + ArenaElements.ROW_GAP;

    private static final double MARK_WIDTH = 2;

    static final double HEIGHT = BAR_Y + ArenaElements.BAR_HEIGHT + ArenaElements.CARD_INSET;

    private final double width;
    private final ArenaPlate element;
    private final ArenaBar bar;
    private final Text title = ArenaElements.caption()
            .setPos(new V3(PADDING, TEXT_Y));
    private final Text value = new Text()
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-PADDING, TEXT_Y));
    private final Text alone = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);
    private final Rectangle mark = new Rectangle()
            .setColor(AbstractMenu.TEXT_HOVER)
            .setSize(new V3(MARK_WIDTH, ArenaElements.BAR_HEIGHT));

    /**
     * @param width the least width of the card
     */
    Meter(double width) {
        this.width = width;
        bar = new ArenaBar(width - PADDING * 2, AbstractMenu.ACCENT);
        bar.setPos(new V3(PADDING, BAR_Y));
        element = new ArenaPlate(ArenaTexture.PLATE, width, HEIGHT);
        element.addChild(bar, mark, title, value, alone);
        element.setEnabled(false);
    }

    ArenaPlate getElement() {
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
        mark.setEnabled(measured && ability.getMark() >= 0);
        if (!measured) {
            alone.setValue(ability.getTitle());
            resize(alone.getSizeX() + PADDING * 2);
            return;
        }
        title.setValue(ability.getTitle());
        value.setValue(ability.getValue());
        resize(title.getSizeX() + value.getSizeX() + PADDING * 3);
        value.setColor(ability.getColor());
        bar.setFillColor(ability.getColor());
        bar.setProgress(ability.getProgress());
        if (ability.getMark() >= 0) {
            mark.setPos(new V3(PADDING + ArenaElements.even(bar.getSizeX() * Math.min(1, ability.getMark()))
                    - MARK_WIDTH / 2, BAR_Y));
        }
    }

    private void resize(double needed) {
        double wide = Math.max(width, ArenaElements.even(needed));
        if (wide != element.getSizeX()) {
            element.setSize(new V3(wide, HEIGHT));
            bar.setWidth(wide - PADDING * 2);
        }
    }

}

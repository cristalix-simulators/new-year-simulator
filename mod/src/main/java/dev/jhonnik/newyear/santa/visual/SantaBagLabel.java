package dev.jhonnik.newyear.santa.visual;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Objects;

/**
 * The card over the bag of Santa: a caption and a bar, with a line between them when there is something to say. The card
 * stands in the world, so it is laid out like a card of the screen and scaled down, and its layers stand a little apart
 * so they do not flicker.
 */
final class SantaBagLabel extends CarvedRectangle {

    private static final double MIN_WIDTH = 160;
    private static final double PADDING = 10;
    private static final double LINE_HEIGHT = 16;
    private static final double TITLE_Y = PADDING;
    private static final double VALUE_Y = TITLE_Y + LINE_HEIGHT + 2;
    private static final double BAR_GAP = 6;
    private static final double BAR_HEIGHT = 12;
    /**
     * Units of the world to a unit of the card.
     */
    private static final double WORLD_SCALE = 0.25;
    private static final double LAYER = -0.1;
    private static final double RENDER_DISTANCE = 32;

    private final Text title = new Text()
            .setColor(AbstractMenu.ACCENT_HOVER)
            .setOriginAndAlign(Relative.TOP)
            .setPos(new V3(0, TITLE_Y, LAYER * 2));
    private final Text value = new Text()
            .setColor(AbstractMenu.TEXT_PRIMARY)
            .setOriginAndAlign(Relative.TOP)
            .setPos(new V3(0, VALUE_Y, LAYER * 2));
    private final ProgressBar bar = new ProgressBar()
            .setSize(new V3(MIN_WIDTH - PADDING * 2, BAR_HEIGHT))
            .setCarveSize(2)
            .setInset(2);

    private String shownTitle;
    private String shownValue;

    SantaBagLabel() {
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setScale(WORLD_SCALE);
        setWorldRenderDistance(RENDER_DISTANCE);

        bar.setColor(AbstractMenu.SURFACE_DIVIDER);
        bar.getBar().setPosZ(LAYER);
        bar.setAutoTextOnTimer(false);
        bar.setText("");

        addChild(title, bar, value);
    }

    /**
     * @param titleKey a key of the caption
     * @param line     a key of the line under it or a ready line, {@code null} for none
     * @param progress the filled part of the bar, 0 to 1
     */
    void show(String titleKey, String line, double progress, Color color) {
        if (!titleKey.equals(shownTitle) || !Objects.equals(line, shownValue)) {
            shownTitle = titleKey;
            shownValue = line;
            title.setValue(TextUtil.getLocalizedText(titleKey));
            value.setEnabled(line != null);
            value.setValue(line == null ? "" : TextUtil.getLocalizedText(line));

            double needed = Math.max(title.getSizeX(), line == null ? 0 : value.getSizeX()) + PADDING * 2;
            double width = Math.max(MIN_WIDTH, Math.ceil(needed / 2) * 2);
            double barY = (line == null ? TITLE_Y : VALUE_Y) + LINE_HEIGHT + BAR_GAP;
            setSize(new V3(width, barY + BAR_HEIGHT + PADDING));
            bar.setSize(new V3(width - PADDING * 2, BAR_HEIGHT));
            bar.setPos(new V3(PADDING, barY, LAYER));
        }
        bar.getBar().setColor(color);
        bar.setProgressInstant(Math.max(0, Math.min(1, progress)));
    }

}

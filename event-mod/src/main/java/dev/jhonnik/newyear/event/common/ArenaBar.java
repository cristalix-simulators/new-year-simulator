package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.NineSlice;
import gg.cristalix.enginex.element.mask.ScissorMask;
import gg.cristalix.enginex.math.V3;

/**
 * A thin bar with no text on it: the track and the fill in its color. The fill keeps the whole width and is cut from the
 * right, so its pattern stays in place while the bar empties.
 */
public final class ArenaBar extends Container {

    private final NineSlice track;
    private final ScissorMask cut = new ScissorMask();
    private final NineSlice fill;
    private double part;

    public ArenaBar(double width, Color color) {
        track = ArenaTexture.BAR_TRACK.slice(width, ArenaElements.BAR_HEIGHT);
        fill = ArenaTexture.BAR_FILL.slice(width, ArenaElements.BAR_HEIGHT);
        fill.setColor(color);
        cut.addChild(fill);
        addChild(track, cut);
        setSize(new V3(width, ArenaElements.BAR_HEIGHT));
        setProgress(0);
    }

    public ArenaBar setWidth(double width) {
        if (width != getSizeX()) {
            setSize(new V3(width, ArenaElements.BAR_HEIGHT));
            track.setSize(new V3(width, ArenaElements.BAR_HEIGHT));
            fill.setSize(new V3(width, ArenaElements.BAR_HEIGHT));
            setProgress(part);
        }
        return this;
    }

    public void setFillColor(Color color) {
        fill.setColor(color);
    }

    /**
     * @param part the filled part, 0 to 1
     */
    public ArenaBar setProgress(double part) {
        this.part = Math.max(0, Math.min(1, part));
        double shown = ArenaElements.even(getSizeX() * this.part);
        cut.setEnabled(shown > 0);
        cut.setSize(new V3(shown, ArenaElements.BAR_HEIGHT));
        return this;
    }

}

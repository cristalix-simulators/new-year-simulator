package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.ui.IcePixelArt;
import dev.jhonnik.newyear.ui.PixelCanvas;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.V3;

import java.util.function.DoubleFunction;

/**
 * Ice wheel of an upgrade: the winning arc is centered at the bottom and covers the chance.
 */
final class ChanceRing extends Container {

    static final int RESOLUTION = 148;

    private static final double CENTER = RESOLUTION / 2.0;
    private static final double INNER_RADIUS = 52;
    private static final double BAND_RADIUS = 55;
    private static final double RIM_RADIUS = 63;
    private static final int[] LOSING_COLORS = {0xFF22364F, 0xFF293954};
    private static final double LOSING_SEGMENT = 30;

    private final PixelCanvas canvas = new PixelCanvas("upgrade-ring", RESOLUTION);
    private final DoubleFunction<Color> winningColor;

    private double percent = -1;

    /**
     * @param winningColor color of the winning arc by the distance from its center, from 0 to 1
     */
    ChanceRing(DoubleFunction<Color> winningColor) {
        this.winningColor = winningColor;

        setSize(new V3(RESOLUTION * 2, RESOLUTION * 2));
        setInteractive(false);
        addChild(canvas);
    }

    void setPercent(double updated) {
        double limited = Math.max(0, Math.min(100, updated));
        if (Double.compare(limited, percent) == 0) {
            return;
        }

        percent = limited;
        canvas.paint(createPixels());
    }

    /**
     * Pointer drawn at the top of its canvas, rotating the canvas moves it around the wheel.
     */
    static PixelCanvas createPointer() {
        int[] pixels = new int[RESOLUTION * RESOLUTION];
        int center = RESOLUTION / 2;

        for (int row = 0; row <= 17; row++) {
            int halfWidth = row <= 8 ? (row + 1) / 2 + 1 : 2;

            for (int x = -halfWidth; x <= halfWidth; x++) {
                boolean outline = row == 0 || row == 17 || Math.abs(x) == halfWidth || row == 9 && Math.abs(x) >= 2;
                int color = outline ? IcePixelArt.OUTLINE : x < 0 ? 0xFFE0FAFF : 0xFF78D5F4;

                IcePixelArt.put(pixels, RESOLUTION, center + x, 5 + row, color);
            }
        }

        PixelCanvas pointer = new PixelCanvas("upgrade-pointer", RESOLUTION);
        pointer.paint(pixels);
        return pointer;
    }

    private int[] createPixels() {
        int[] pixels = new int[RESOLUTION * RESOLUTION];
        double halfSweep = percent * 1.8;

        for (int y = 0; y < RESOLUTION; y++) {
            for (int x = 0; x < RESOLUTION; x++) {
                double dx = x + 0.5 - CENTER;
                double dy = y + 0.5 - CENTER;
                double radius = Math.hypot(dx, dy);

                if (radius < INNER_RADIUS) {
                    continue;
                }

                int color;
                if (radius < BAND_RADIUS) {
                    color = radius < INNER_RADIUS + 1.5 ? IcePixelArt.OUTLINE : IcePixelArt.FRAME;
                } else if (radius < RIM_RADIUS) {
                    double bearing = (Math.toDegrees(Math.atan2(dy, dx)) + 450) % 360;
                    double offset = Math.abs(bearing - 180);

                    if (halfSweep > 0 && offset <= halfSweep) {
                        Color fill = winningColor.apply(offset / 180);
                        color = argb(radius >= RIM_RADIUS - 2 ? fill.lerpRGB(Palette.WHITE, 0.35) : fill);
                    } else {
                        color = LOSING_COLORS[(int) (bearing / LOSING_SEGMENT) % LOSING_COLORS.length];
                    }
                } else {
                    color = IcePixelArt.rimColor(radius - RIM_RADIUS, dx + dy < 0);
                }

                pixels[y * RESOLUTION + x] = color;
            }
        }

        int center = RESOLUTION / 2;
        IcePixelArt.drawCrystal(pixels, RESOLUTION, center - 67, center, 5);
        IcePixelArt.drawCrystal(pixels, RESOLUTION, center + 66, center, 5);
        return pixels;
    }

    private static int argb(Color color) {
        return 0xFF000000 | color.getIntR() << 16 | color.getIntG() << 8 | color.getIntB();
    }

}

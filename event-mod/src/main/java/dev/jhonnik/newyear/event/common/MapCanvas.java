package dev.jhonnik.newyear.event.common;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import org.lwjgl.opengl.GL11;

/**
 * The field of a map drawn with flat shapes, in the pixels of the field: {@code 0..fieldSize} on both axes.
 */
public abstract class MapCanvas extends Container {

    public static final int FIELD_COLOR = Palette.GREY_DARK.getDecimal(0.95);
    public static final int FRAME_COLOR = Palette.CYAN_LIGHT.getDecimal(0.2);
    public static final int OUTLINE_COLOR = Palette.BLACK.getDecimal(1);

    private static final int CIRCLE_PIECES = 32;

    protected final double fieldSize;
    private BufferBuilder buffer;

    protected MapCanvas(double fieldSize) {
        this.fieldSize = fieldSize;
    }

    /**
     * Draws the map with the shapes of this class.
     */
    protected abstract void paint();

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE,
                GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();

        Tessellator tessellator = Enginex.getTessellator();
        buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        paint();
        tessellator.draw();

        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    protected static int fade(int color, double alpha) {
        return (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
    }

    protected void box(double left, double top, double width, double height, int color) {
        quad(left, top, left + width, top, left + width, top + height, left, top + height, color);
    }

    protected void frame(double left, double top, double width, double height) {
        box(left, top, width, 2, FRAME_COLOR);
        box(left, top + height - 2, width, 2, FRAME_COLOR);
        box(left, top + 2, 2, height - 4, FRAME_COLOR);
        box(left + width - 2, top + 2, 2, height - 4, FRAME_COLOR);
    }

    /**
     * A line between two points, cut at the edges of the field.
     */
    protected void line(double ax, double ay, double bx, double by, double width, int color) {
        double dx = bx - ax;
        double dy = by - ay;
        double inset = width / 2;
        double[] range = {0, 1};
        if (!clip(-dx, ax - inset, range) || !clip(dx, fieldSize - inset - ax, range)
                || !clip(-dy, ay - inset, range) || !clip(dy, fieldSize - inset - ay, range)) {
            return;
        }
        double startX = ax + dx * range[0];
        double startY = ay + dy * range[0];
        double endX = ax + dx * range[1];
        double endY = ay + dy * range[1];
        double length = Math.hypot(endX - startX, endY - startY);
        if (length < 0.001) {
            return;
        }
        double sideX = -(endY - startY) / length * inset;
        double sideY = (endX - startX) / length * inset;
        quad(startX + sideX, startY + sideY, endX + sideX, endY + sideY,
                endX - sideX, endY - sideY, startX - sideX, startY - sideY, color);
    }

    /**
     * One edge of the cut of a line, by Liang and Barsky: narrows the visible part of it.
     */
    private static boolean clip(double step, double room, double[] range) {
        if (step == 0) {
            return room >= 0;
        }
        double at = room / step;
        if (step < 0) {
            range[0] = Math.max(range[0], at);
        } else {
            range[1] = Math.min(range[1], at);
        }
        return range[0] <= range[1];
    }

    protected boolean inside(double px, double py, double reach) {
        return px >= reach && px <= fieldSize - reach && py >= reach && py <= fieldSize - reach;
    }

    /**
     * A diamond around a point, left out when it does not fit on the field.
     */
    protected void dot(double px, double py, double radius, int color) {
        if (inside(px, py, radius)) {
            quad(px, py - radius, px + radius, py, px, py + radius, px - radius, py, color);
        }
    }

    /**
     * A square around a point, left out when it does not fit on the field.
     */
    protected void square(double px, double py, double half, int color) {
        if (inside(px, py, half)) {
            box(px - half, py - half, half * 2, half * 2, color);
        }
    }

    /**
     * An arrow head around a point, looking along the unit direction.
     */
    protected void arrow(double px, double py, double dx, double dy, double size, int color) {
        double tipX = px + dx * size;
        double tipY = py + dy * size;
        double backX = px - dx * size * 0.3;
        double backY = py - dy * size * 0.3;
        double wingX = px - dx * size * 0.8;
        double wingY = py - dy * size * 0.8;
        quad(tipX, tipY, wingX - dy * size * 0.75, wingY + dx * size * 0.75, backX, backY,
                wingX + dy * size * 0.75, wingY - dx * size * 0.75, color);
    }

    /**
     * A filled circle, pressed to the edges of the field where it goes over them.
     */
    protected void disc(double px, double py, double radius, int color) {
        for (int i = 0; i < CIRCLE_PIECES; i += 2) {
            quad(px, py, edgeX(px, radius, i), edgeY(py, radius, i), edgeX(px, radius, i + 1),
                    edgeY(py, radius, i + 1), edgeX(px, radius, i + 2), edgeY(py, radius, i + 2), color);
        }
    }

    protected void circle(double px, double py, double radius, double width, int color) {
        for (int i = 0; i < CIRCLE_PIECES; i++) {
            double from = 2 * Math.PI * i / CIRCLE_PIECES;
            double to = 2 * Math.PI * (i + 1) / CIRCLE_PIECES;
            line(px + Math.cos(from) * radius, py + Math.sin(from) * radius,
                    px + Math.cos(to) * radius, py + Math.sin(to) * radius, width, color);
        }
    }

    private double edgeX(double px, double radius, int piece) {
        return clamp(px + Math.cos(2 * Math.PI * piece / CIRCLE_PIECES) * radius);
    }

    private double edgeY(double py, double radius, int piece) {
        return clamp(py + Math.sin(2 * Math.PI * piece / CIRCLE_PIECES) * radius);
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(fieldSize, value));
    }

    protected void quad(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy,
                        int color) {
        vertex(ax, ay, color);
        vertex(bx, by, color);
        vertex(cx, cy, color);
        vertex(dx, dy, color);
    }

    private void vertex(double px, double py, int color) {
        buffer.pos(px, py, 0)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF,
                        (int) ((color >>> 24) * getAbsoluteAlpha()))
                .endVertex();
    }

}

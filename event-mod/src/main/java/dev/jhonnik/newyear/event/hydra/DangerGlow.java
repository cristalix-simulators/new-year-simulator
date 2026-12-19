package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import org.lwjgl.opengl.GL11;

/**
 * The light at the edges of the screen that tells about danger without words. While the player stands in a danger it
 * breathes in its color, faster and stronger the closer the hit is; what comes along the floor lights only the bottom.
 * A hit is one sharp red flash that fades. The middle of the screen always stays clear.
 */
final class DangerGlow {

    /**
     * How far the light reaches from an edge, in parts of the height of the screen.
     */
    private static final double SIDE_REACH = 0.22;
    private static final double BOTTOM_REACH = 0.34;
    private static final int BANDS = 6;
    private static final double WARNING_ALPHA_FROM = 0.3;
    private static final double WARNING_ALPHA_TO = 0.6;
    private static final double HIT_ALPHA = 0.9;
    private static final double HIT_SECONDS = 0.5;
    private static final int HIT_COLOR = Palette.RED.getDecimal(0);
    /**
     * How fast the light follows the danger, a second.
     */
    private static final double FOLLOW_RATE = 12;
    /**
     * The breathing in radians a second. It stays under three flashes a second, faster ones are harmful to some people.
     */
    private static final double BREATH_FROM = 5;
    private static final double BREATH_TO = 14;
    private static final double BREATH_DEPTH = 0.4;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0);
    private final Edges edges = new Edges();

    private FrostHydraZones.Danger danger;
    private double urgency;
    private int warningColor;
    private boolean floorOnly;
    private double warning;
    private double breath;
    private double hit;
    private double hitStrength;

    /**
     * Puts the light under the rest of the HUD, so it has to be called before the others do it.
     */
    void init() {
        edges.setOriginAndAlign(Relative.CENTER);
        root.addChild(edges);
        root.attach();
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
        if (!visible) {
            danger = null;
            hit = 0;
        }
    }

    /**
     * @param danger  what the player is in, {@code null} for nothing
     * @param urgency how close the hit is, 0 to 1
     */
    void warn(FrostHydraZones.Danger danger, double urgency) {
        this.danger = danger;
        if (danger != null) {
            this.urgency = urgency;
            warningColor = danger.getColor();
            floorOnly = danger == FrostHydraZones.Danger.WAVE;
        }
    }

    /**
     * @param strength how hard the hit was, 0 to 1
     */
    void hit(double strength) {
        hit = 1;
        hitStrength = Math.max(0, Math.min(1, strength));
    }

    /**
     * Every frame: the light follows the danger and the flash fades.
     */
    void frame(double seconds) {
        double target = danger == null ? 0
                : WARNING_ALPHA_FROM + (WARNING_ALPHA_TO - WARNING_ALPHA_FROM) * urgency;
        warning += (target - warning) * Math.min(1, seconds * FOLLOW_RATE);
        breath += seconds * (BREATH_FROM + (BREATH_TO - BREATH_FROM) * urgency);
        hit = Math.max(0, hit - seconds / HIT_SECONDS);
        V3 screen = Overlay.get().getSize();
        edges.setSize(new V3(screen.getX(), screen.getY()));
    }

    private final class Edges extends Container {

        private BufferBuilder buffer;

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
            double warned = warning * (1 - BREATH_DEPTH * (0.5 + 0.5 * Math.sin(breath)));
            double struck = hit * hit * HIT_ALPHA * (0.5 + 0.5 * hitStrength);
            if (warned < 0.01 && struck < 0.01) {
                return;
            }
            GlStateManager.enableBlend();
            // The HUD is drawn into a buffer with its own alpha: the light adds to it, or it would wipe what is under it.
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE,
                    GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);

            Tessellator tessellator = Enginex.getTessellator();
            buffer = tessellator.getBufferBuilder();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            light(warningColor, warned, !floorOnly);
            light(HIT_COLOR, struck, true);
            tessellator.draw();

            GlStateManager.shadeModel(GL11.GL_FLAT);
            GlStateManager.enableAlpha();
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1, 1, 1, 1);
        }

        private void light(int color, double alpha, boolean around) {
            double width = getSize().getX();
            double height = getSize().getY();
            double side = height * SIDE_REACH;
            for (int band = 0; band < BANDS; band++) {
                double from = (double) band / BANDS;
                double to = (band + 1.0) / BANDS;
                double near = alpha * falloff(from);
                double far = alpha * falloff(to);
                double bottom = height * BOTTOM_REACH;
                across(height - bottom * from, height - bottom * to, width, color, near, far);
                if (around) {
                    across(side * from, side * to, width, color, near, far);
                    along(side * from, side * to, height, color, near, far);
                    along(width - side * from, width - side * to, height, color, near, far);
                }
            }
        }

        /**
         * The light is strong at the very edge and dies out smoothly toward the middle.
         */
        private double falloff(double part) {
            return (1 - part) * (1 - part);
        }

        private void across(double nearY, double farY, double width, int color, double near, double far) {
            vertex(0, nearY, color, near);
            vertex(width, nearY, color, near);
            vertex(width, farY, color, far);
            vertex(0, farY, color, far);
        }

        private void along(double nearX, double farX, double height, int color, double near, double far) {
            vertex(nearX, 0, color, near);
            vertex(nearX, height, color, near);
            vertex(farX, height, color, far);
            vertex(farX, 0, color, far);
        }

        private void vertex(double x, double y, int color, double alpha) {
            buffer.pos(x, y, 0)
                    .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF,
                            (int) (alpha * 255 * getAbsoluteAlpha()))
                    .endVertex();
        }

    }

}

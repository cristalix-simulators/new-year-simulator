package dev.jhonnik.newyear.gift.delivery;

import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.entity.PlayerModelPart;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.util.EnumHandSide;
import gg.cristalix.enginex.Enginex;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

final class GiftArmRenderer {
    private static final FloatBuffer FLOAT_STATE = ByteBuffer.allocateDirect(16 * Float.BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer();
    private static final IntBuffer INT_STATE = ByteBuffer.allocateDirect(16 * Integer.BYTES)
            .order(ByteOrder.nativeOrder()).asIntBuffer();
    private static final int[][] FACES = {
            {5, 1, 2, 6}, {0, 4, 7, 3}, {5, 4, 0, 1},
            {2, 3, 7, 6}, {1, 0, 3, 2}, {4, 5, 6, 7}
    };

    private GiftArmRenderer() {
    }

    static void render(EntityPlayerSP player, float pitch) {
        boolean left = player.getPrimaryHand() == EnumHandSide.LEFT;
        int texture = GlStateManager.getBoundTexture();
        boolean lighting = GlStateManager.glGetBoolean(GL11.GL_LIGHTING);
        boolean culling = GlStateManager.glGetBoolean(GL11.GL_CULL_FACE);
        boolean textured = GlStateManager.glGetBoolean(GL11.GL_TEXTURE_2D);
        boolean alpha = GlStateManager.glGetBoolean(GL11.GL_ALPHA_TEST);

        double side = left ? -1.0 : 1.0;
        double charge = Math.max(0.0, Math.min(1.0, (-pitch - 1.90) / 0.25));

        double handY = -0.32 + charge * 0.12;
        double handZ = -0.90 - charge * 0.04;

        INT_STATE.clear();
        GlStateManager.glGetInteger(GL11.GL_ALPHA_TEST_FUNC, INT_STATE);
        int alphaFunction = INT_STATE.get(0);
        FLOAT_STATE.clear();
        GlStateManager.glGetFloat(GL11.GL_ALPHA_TEST_REF, FLOAT_STATE);
        float alphaReference = FLOAT_STATE.get(0);
        GlStateManager.glGetFloat(GL11.GL_CURRENT_COLOR, FLOAT_STATE);
        float red = FLOAT_STATE.get(0), green = FLOAT_STATE.get(1);
        float blue = FLOAT_STATE.get(2), opacity = FLOAT_STATE.get(3);
        GlStateManager.pushMatrix();
        try {
            Enginex.getClientApi().renderEngine().bindTexture(player.getLocationSkin());
            GlStateManager.enableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);

            GlStateManager.translate(side * 0.36, handY, handZ);
            GlStateManager.rotate((float) (12.0 * side), 0, 0, 1);
            GlStateManager.rotate((float) -Math.toDegrees(pitch), 1, 0, 0);
            GlStateManager.translate(0, 0.75, 0);
            GlStateManager.scale(1.0 / 16, -1.0 / 16, -1.0 / 16);

            int width = "slim".equals(player.getSkinType()) ? 3 : 4;
            box(width, left ? 32 : 40, left ? 48 : 16, 0);
            if (player.isWearing(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE)) {
                box(width, left ? 48 : 40, left ? 48 : 32, 0.25);
            }
        } finally {
            GlStateManager.bindTexture(texture);
            if (lighting) GlStateManager.enableLighting();
            if (culling) GlStateManager.enableCull();
            if (!textured) GlStateManager.disableTexture2D();
            GlStateManager.alphaFunc(alphaFunction, alphaReference);
            if (!alpha) GlStateManager.disableAlpha();
            GlStateManager.resetColor();
            GlStateManager.color(red, green, blue, opacity);
            GlStateManager.popMatrix();
        }
    }

    private static void box(int width, int u, int v, double inflate) {
        double x0 = -width / 2.0 - inflate, x1 = width / 2.0 + inflate;
        double y0 = -inflate, y1 = 12 + inflate;
        double z0 = -2 - inflate, z1 = 2 + inflate;
        double[][] vertices = {
                {x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
                {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}
        };
        int[][] uv = {
                {u + 4 + width, v + 4, u + 8 + width, v + 16},
                {u, v + 4, u + 4, v + 16},
                {u + 4, v, u + 4 + width, v + 4},
                {u + 4 + width, v + 4, u + 4 + width * 2, v},
                {u + 4, v + 4, u + 4 + width, v + 16},
                {u + 8 + width, v + 4, u + 8 + width * 2, v + 16}
        };
        Tessellator tessellator = Enginex.getClientApi().tessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int face = 0; face < FACES.length; face++) {
            for (int corner = 0; corner < 4; corner++) {
                double[] point = vertices[FACES[face][corner]];
                double tx = uv[face][corner == 0 || corner == 3 ? 2 : 0] / 64.0;
                double ty = uv[face][corner < 2 ? 1 : 3] / 64.0;
                buffer.pos(point[0], point[1], point[2]).tex(tx, ty).color(255, 255, 255, 255).endVertex();
            }
        }
        tessellator.draw();
    }
}

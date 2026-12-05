package dev.jhonnik.newyear.ui;

import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.DynamicTexture;
import dev.xdark.clientapi.texture.RenderEngine;
import gg.cristalix.enginex.Enginex;

/**
 * Shared pixels of the ice styled wheels. Textures are square, one texture pixel is one game pixel.
 */
public final class IcePixelArt {

    public static final int OUTLINE = 0xFF112238;
    public static final int FRAME = 0xFF3B7597;
    public static final double RIM_THICKNESS = 8;

    private IcePixelArt() {
    }

    /**
     * Color of the ice rim at the given depth from its inner edge, zero outside of it.
     */
    public static int rimColor(double depth, boolean lightSide) {
        if (depth < 0 || depth > RIM_THICKNESS) {
            return 0;
        }
        if (depth < 1.5) {
            return OUTLINE;
        }
        if (depth < 3) {
            return FRAME;
        }
        if (depth < 6) {
            return lightSide ? 0xFFB6EEFF : 0xFF65BADC;
        }
        if (depth < 7) {
            return lightSide ? 0xFF67BFE0 : 0xFF397494;
        }
        return 0xFF15263C;
    }

    public static void drawCrystal(int[] pixels, int resolution, int centerX, int centerY, int radius) {
        for (int y = -radius; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                int distance = Math.abs(x) + Math.abs(y);

                if (distance > radius) {
                    continue;
                }

                int color;
                if (distance == radius) {
                    color = 0xFF214B6B;
                } else if (x + y < 0) {
                    color = 0xFFC6F4FF;
                } else {
                    color = 0xFF68C9EB;
                }

                put(pixels, resolution, centerX + x, centerY + y, color);
            }
        }
    }

    public static void put(int[] pixels, int resolution, int x, int y, int color) {
        if (x >= 0 && x < resolution && y >= 0 && y < resolution) {
            pixels[y * resolution + x] = color;
        }
    }

    public static DynamicTexture upload(ResourceLocation location, int resolution, int[] pixels) {
        RenderEngine engine = Enginex.getClientApi().renderEngine();
        DynamicTexture texture = engine.newDynamicTexture(resolution, resolution, pixels);

        engine.loadTexture(location, texture);
        engine.bindTexture(texture);
        texture.setBlurMipmap(false, false);

        return texture;
    }

}

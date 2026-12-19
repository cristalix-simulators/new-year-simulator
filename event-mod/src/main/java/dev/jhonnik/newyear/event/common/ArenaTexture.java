package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.element.NineSlice;
import gg.cristalix.enginex.math.V3;

/**
 * The textures the screens of the arena games are drawn with. Each one is stretched by nine slices: the corners keep
 * their pixels, the sides and the middle stretch or repeat. One pixel of a texture is two units.
 */
public enum ArenaTexture {

    /**
     * A plate of the HUD: the clock, the messages, the cards of the abilities and the effects.
     */
    PLATE("plate", 16, 16, 5, true),
    BAR_TRACK("bar_track", 8, 6, 2, true),
    /**
     * Light, it takes the color of the bar; its pattern repeats instead of stretching.
     */
    BAR_FILL("bar_fill", 8, 6, 2, false);

    private static final double UNITS_PER_PIXEL = 2;

    private final ResourceLocation location;
    private final int width;
    private final int height;
    private final double border;
    private final boolean stretched;

    ArenaTexture(String name, int width, int height, double border, boolean stretched) {
        this.location = SimulatorTexture.register(SimulatorTexture.BASE + "arena/" + name + ".png");
        this.width = width;
        this.height = height;
        this.border = border;
        this.stretched = stretched;
    }

    public NineSlice slice(double sizeX, double sizeY) {
        SimulatorTexture.reload(location);
        return new NineSlice(location)
                .setTextureSize(width, height)
                .setBorder(border)
                .setBorderScale(UNITS_PER_PIXEL)
                .setStretchInner(stretched)
                .setSize(new V3(sizeX, sizeY));
    }

}

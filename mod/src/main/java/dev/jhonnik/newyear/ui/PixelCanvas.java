package dev.jhonnik.newyear.ui;

import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.DynamicTexture;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

/**
 * Square element showing generated pixels. The texture is uploaded on the next rendered frame, so
 * it may be painted while the menu is still being constructed.
 */
public final class PixelCanvas extends Container {

    private final int resolution;
    private final ResourceLocation location;
    private final Image image;

    private DynamicTexture texture;
    private int[] pending;

    public PixelCanvas(String name, int resolution) {
        this.resolution = resolution;
        this.location = ResourceLocation.of("newyear", "generated/" + name + "-" + UUID.randomUUID());

        V3 size = new V3(resolution * 2, resolution * 2);
        this.image = new Image()
                .setSize(size)
                .setInteractive(false)
                .setEnabled(false);

        setSize(size);
        setInteractive(false);
        addChild(image);
        registerEvent(PreRenderEvent.class, event -> flush());
    }

    public void paint(int[] pixels) {
        pending = pixels;
    }

    private void flush() {
        if (pending == null) {
            return;
        }

        if (texture == null) {
            texture = IcePixelArt.upload(location, resolution, pending);
            image.setTexture(location);
            image.setEnabled(true);
        } else {
            System.arraycopy(pending, 0, texture.getTextureData(), 0, pending.length);
            texture.updateDynamicTexture();
        }

        pending = null;
    }

}

package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.NineSlice;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.V3;

/**
 * A plate drawn with a texture, with the content on it. The texture is the first child: a slice adds its pieces as its
 * own children when it is first drawn, so the content cannot lie in the slice itself.
 */
public final class ArenaPlate extends Container {

    private final NineSlice texture;

    public ArenaPlate(ArenaTexture type, double sizeX, double sizeY) {
        texture = type.slice(sizeX, sizeY);
        addChild(texture);
        super.setSize(new V3(sizeX, sizeY));
    }

    /**
     * A plate that grows and shrinks with what is in the layout.
     */
    public static ArenaPlate around(VerticalLayout content, double inset) {
        ArenaPlate plate = new ArenaPlate(ArenaTexture.PLATE, 0, 0);
        content.setPos(new V3(inset, inset));
        plate.addChild(content);
        plate.wrap(content, inset);
        content.registerEvent(LayoutRescaleEvent.class, event -> plate.wrap(content, inset));
        return plate;
    }

    private void wrap(VerticalLayout content, double inset) {
        setSize(new V3(ArenaElements.even(content.getSizeX() + inset * 2),
                ArenaElements.even(content.getSizeY() + inset * 2)));
    }

    @Override
    public Container setSize(V3 size) {
        texture.setSize(new V3(size.getX(), size.getY()));
        return super.setSize(size);
    }

}

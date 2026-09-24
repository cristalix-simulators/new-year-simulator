package dev.jhonnik.newyear.wrappingpaper.button;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class WrappingPaperCraftButtonData implements VisualObjectData {

    public static final String TYPE = "wrapping-paper-craft-button";

    private UUID id;
    private String key;
    private String text;
    private String texture;
    private double[] size;
    private double[] pos;
    private double[] rotation;

    @Override
    public String getType() {
        return TYPE;
    }

    public WrappingPaperCraftButtonData copy() {
        WrappingPaperCraftButtonData copy = new WrappingPaperCraftButtonData();
        copy.setId(id);
        copy.setKey(key);
        copy.setText(text);
        copy.setTexture(texture);
        copy.setSize(size);
        copy.setPos(pos);
        copy.setRotation(rotation);
        return copy;
    }
}
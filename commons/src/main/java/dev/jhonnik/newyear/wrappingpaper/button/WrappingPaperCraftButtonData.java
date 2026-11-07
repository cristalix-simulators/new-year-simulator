package dev.jhonnik.newyear.wrappingpaper.button;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class WrappingPaperCraftButtonData implements VisualObjectData {

    public static final String TYPE = "wrapping-paper-craft-button";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("text")
    private String text;
    @SerializedName("texture")
    private String texture;
    @SerializedName("size")
    private double[] size;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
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
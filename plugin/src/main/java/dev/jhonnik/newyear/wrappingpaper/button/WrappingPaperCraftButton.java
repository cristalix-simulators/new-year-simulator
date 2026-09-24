package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.function.Consumer;

public class WrappingPaperCraftButton extends WorldVisualObject implements RotatableWorldObject {

    private final WrappingPaperCraftButtonData data;
    private Consumer<NewYearPlayer> onClick = player -> {};

    public WrappingPaperCraftButton(Location location) {
        this.data = new WrappingPaperCraftButtonData();

        super(location);

        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        return data.copy();
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setPos(MessageUtils.toArray(location));
    }

    @Override
    public void setRotation(double[] rotation) {
        data.setRotation(rotation);
    }

    public void setText(String text) {
        data.setText(text);
    }

    public void setTexture(String texture) {
        data.setTexture(texture);
    }

    public void setSize(double[] size) {
        data.setSize(size);
    }

    public void setOnClick(Consumer<NewYearPlayer> onClick) {
        this.onClick = onClick;
    }

    public void click(NewYearPlayer player) {
        onClick.accept(player);
    }
}
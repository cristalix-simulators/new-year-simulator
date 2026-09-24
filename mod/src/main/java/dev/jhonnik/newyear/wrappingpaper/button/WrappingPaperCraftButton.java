package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.NewYearTexture;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class WrappingPaperCraftButton extends Button implements VisualObject {

    private final UUID objectId;
    private Image icon;

    public WrappingPaperCraftButton(UUID objectId) {
        this.objectId = objectId;

        setButtonColor(ButtonColor.PURPLE);
        setCarveSize(1);
        setOutline(4);
        setOrigin(new V3(0.5, 0.5, 0.5));

        getTextElement()
                .setFont(Font.MINECRAFT_TEN_V2)
                .setLineHeight(14)
                .setScale(0.23)
                .setPos(new V3(6, 1, -0.02));
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public Button setSize(V3 size) {
        V3 scaledSize = size.multiply(16);

        setRenderSize(new V3(
                scaledSize.getX(),
                scaledSize.getY(),
                scaledSize.getX()
        ));

        updateIconSize(scaledSize);

        return super.setSize(scaledSize);
    }

    public void applyData(WrappingPaperCraftButtonData data) {
        setSize(MessageUtils.from(data.getSize()));
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));
        setText(data.getText());

        applyTexture(data.getTexture());
    }

    private void applyTexture(String texture) {
        if (texture == null || texture.trim().isEmpty()) {
            if (icon != null) {
                removeChild(icon);
                icon = null;
            }
            return;
        }

        if (icon != null) {
            removeChild(icon);
        }

        icon = SimulatorTexture.image(SimulatorTexture.register(texture))
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(3, 0.5, -0.02));

        addChild(icon);

        updateIconSize(getSize());
    }

    private void updateIconSize(V3 size) {
        if (icon == null) {
            return;
        }

        double iconSize = Math.min(size.getX(), size.getY()) * 0.52;

        icon.setSize(new V3(iconSize, iconSize, 1));
    }
}
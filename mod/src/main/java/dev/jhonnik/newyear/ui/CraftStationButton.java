package dev.jhonnik.newyear.ui;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

/**
 * The button of a craft station in the world: a purple button with an icon and a text. Stations of different crafts
 * differ only in the size and the place of the text.
 */
public abstract class CraftStationButton extends Button implements VisualObject {

    private final UUID objectId;
    private Image icon;

    protected CraftStationButton(UUID objectId, double textScale, V3 textPos) {
        this.objectId = objectId;

        setButtonColor(ButtonColor.PURPLE);
        setCarveSize(1);
        setOutline(4);
        setOrigin(new V3(0.5, 0.5, 0.5));

        getTextElement()
                .setFont(Font.MINECRAFT_TEN_V2)
                .setLineHeight(14)
                .setOriginAndAlign(Relative.CENTER)
                .setScale(textScale)
                .setPos(new V3(textPos.getX(), -2, textPos.getZ()));

        Text openHint = new Text(NewYearI18n.COMMON_CRAFT_STATION_OPEN)
                .setOriginAndAlign(Relative.CENTER)
                .setScale(0.24)
                .setPos(new V3(textPos.getX(), 4, textPos.getZ()))
                .setInteractive(false);
        addChild(openHint);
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

    protected void applyData(double[] size, double[] pos, double[] rotation, String text, String texture) {
        setSize(MessageUtils.from(size));
        setPos(MessageUtils.from(pos));
        setRotation(MessageUtils.from(rotation));
        setText(text);

        applyTexture(texture);
    }

    private void applyTexture(String texture) {
        if (icon != null) {
            removeChild(icon);
            icon = null;
        }

        if (texture == null || texture.trim().isEmpty()) {
            return;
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

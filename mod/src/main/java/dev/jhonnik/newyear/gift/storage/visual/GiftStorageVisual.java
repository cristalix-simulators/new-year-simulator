package dev.jhonnik.newyear.gift.storage.visual;

import dev.jhonnik.newyear.gift.storage.GiftStorageVisualData;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;

public class GiftStorageVisual extends AbstractElement<GiftStorageVisual> implements VisualObject {

    private UUID objectId;
    @Getter
    private GiftStorageVisualData data;
    private WorldBedrockModel model;

    private final Text nameText = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(0.3)
            .setPosZ(-0.02)
            .setOriginAndAlign(Relative.CENTER);

    private final VerticalLayout namePlate = new VerticalLayout()
            .setInset(new V3(7, 3))
            .setColor(Palette.BLACK_62)
            .setCarveSize(2)
            .setOriginAndAlign(Relative.CENTER)
            .addChild(nameText);

    public GiftStorageVisual(GiftStorageVisualData data) {
        setOrigin(new V3(0.5, 0, 0.5));

        VisualUtils.registerRotation(namePlate);
        addChild(namePlate);

        applyData(data);
    }

    public void applyData(GiftStorageVisualData data) {
        boolean modelChanged = this.data == null
                || !Objects.equals(
                this.data.getModelDisplay(),
                data.getModelDisplay()
        );

        this.data = data;
        this.objectId = data.getId();

        setPos(MessageUtils.from(data.getPosition()));
        setRotation(MessageUtils.from(data.getRotation()));
        setSize(MessageUtils.from(data.getSize()));

        nameText.setValue("§f" + data.getDisplayName());
        double height = data.getSize().length > 1 ? data.getSize()[1] * 16 : 16;
        namePlate.setPos(new V3(0, -height - 10, -0.05));

        if (!modelChanged) {
            return;
        }

        if (model != null) {
            removeChild(model);
        }

        model = WorldCompoundDisplay.createModel(data.getModelDisplay());
        model.setAlign(new V3(0.5, 0, 0.5));

        addChild(model);
    }

    @Override
    public GiftStorageVisual setSize(V3 size) {
        setRenderSize(size.multiply(16));
        return super.setSize(size);
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
    }
}
package dev.jhonnik.newyear.gift.storage.visual;

import dev.jhonnik.newyear.gift.storage.GiftStorageVisualData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class GiftStorageHoverInfo extends VerticalLayout {

    private static final String ACTION_TEXT = "\uE3FF §7Чтобы открыть";

    private final Text nameText;
    private final Text giftsText;
    private final Text actionText;

    public GiftStorageHoverInfo() {
        nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);

        giftsText = new Text()
                .setScale(1.16)
                .setOriginAndAlign(Relative.CENTER);

        actionText = new Text(ACTION_TEXT)
                .setScale(1)
                .setPos(new V3(0, 4))
                .setOriginAndAlign(Relative.CENTER);

        setInset(12);
        setSpacing(6);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        addChild(nameText, giftsText, actionText);
    }

    public void update(GiftStorageVisualData data) {
        nameText.setValue("§f" + data.getDisplayName());

        giftsText.setValue(
                "§7Подарков на складе: §f"
                        + data.getGiftCount()
                        + "§7/§f"
                        + data.getGiftCapacity()
        );
    }
}
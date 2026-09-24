package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class FlowerHoverInfo extends VerticalLayout {

    private final Text nameText;
    private final Text rarityText;
    private final Text durationText;
    private final Text actionText;

    private static final String ACTION_TEXT = "\uE3FF §7Для добычи";
    private static final String HARVESTING_TEXT = "§fИдёт добыча...";

    public FlowerHoverInfo() {
        nameText = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1.24).setOriginAndAlign(Relative.CENTER);

        rarityText = new Text().setScale(1.16).setOriginAndAlign(Relative.CENTER);

        durationText = new Text().setScale(1.16).setOriginAndAlign(Relative.CENTER);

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

        addChild(nameText, rarityText, durationText, actionText);
    }

    public void update(FlowerVisualData data, boolean harvesting) {
        long totalMillis = data.getHarvestDurationMillis();

        nameText.setValue(
                data.getRarity().getTextColor()
                        + data.getDisplayName()
                        + " §7(Ур. "
                        + data.getLevel()
                        + ")"
        );

        rarityText.setValue("§7Редкость: " + data.getRarity().getColoredDisplayName());

        long effectiveMillis = data.getEffectiveHarvestDurationMillis();

        durationText.setValue(
                "§7Время добычи: §f"
                        + formatSeconds(totalMillis)
                        + " сек. §8→ §a"
                        + formatSeconds(effectiveMillis)
                        + " сек."
        );

        actionText.setValue(
                harvesting
                        ? HARVESTING_TEXT
                        : ACTION_TEXT
        );
    }

    private String formatSeconds(long millis) {
        String value = String.format(
                java.util.Locale.US,
                "%.2f",
                millis / 1000.0
        );

        return value
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }
}

package dev.jhonnik.newyear.tool.upgrade;

import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToolUpgradeStatusElement
        extends CarvedRectangle {

    private static final String COMPLETED_ICON = "\uE0EB";
    private static final String UNCOMPLETED_ICON = "\uE0EC";

    public ToolUpgradeStatusElement(
            String message,
            boolean completed
    ) {
        Text text = new Text(
                getIcon(completed)
                        + " §r"
                        + message
        )
                .setScale(1)
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);

        setSize(new V3(432, 34));
        setCarveSize(2);

        setColor(
                completed
                        ? Palette.GREEN_62
                        : Palette.RED_62
        );

        addChild(text);
    }

    private static String getIcon(boolean completed) {
        return completed
                ? "§a" + COMPLETED_ICON
                : "§c" + UNCOMPLETED_ICON;
    }
}
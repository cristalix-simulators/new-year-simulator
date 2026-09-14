package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class ToolUpgradeOptionElement extends Button {

    public static final V3 SIZE = new V3(432, 44);

    private final ToolUpgradeView upgrade;

    public ToolUpgradeOptionElement(ToolUpgradeView upgrade) {
        this.upgrade = upgrade;

        Text name = new Text(upgrade.getDisplayName())
                .setScale(1)
                .setPos(new V3(12, -8))
                .setOriginAndAlign(Relative.LEFT);

        Text value = new Text(getValueText())
                .setScale(1)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(12, 9))
                .setOriginAndAlign(Relative.LEFT);

        Text level = new Text(getLevelText())
                .setScale(1)
                .setPos(new V3(-12, 0))
                .setOriginAndAlign(Relative.RIGHT);

        Container content = new Container()
                .setSize(SIZE)
                .addChild(
                        name,
                        value,
                        level
                );

        setSize(SIZE);

        setButtonColor(
                ButtonColor.GRAY_62
                        .withHoverOutlineColor(Palette.BLUE_LIGHT)
                        .withActiveOutlineColor(Palette.BLUE)
                        .withNonActiveColor(
                                Palette.BLUE.alpha(0.22)
                        )
                        .withNonActiveOutlineColor(Palette.BLUE)
        );

        if (upgrade.getDescription() != null
                && !upgrade.getDescription().isEmpty()) {
            setTooltip(upgrade.getDescription());
        }

        addChild(content);
    }

    private String getValueText() {
        if (upgrade.isMaximumLevel()) {
            return upgrade.getCurrentValue();
        }

        return upgrade.getCurrentValue()
                + " → "
                + upgrade.getNextValue();
    }

    private String getLevelText() {
        if (upgrade.isMaximumLevel()) {
            return "§aMAX";
        }

        return "§b"
                + formatLevel(upgrade.getCurrentLevel())
                + " → "
                + formatLevel(upgrade.getNextLevel());
    }

    private static String formatLevel(int level) {
        return level <= 0
                ? "0"
                : NumberUtils.toRoman(level);
    }

    public void setSelected(boolean selected) {
        /*
         * Non-active стиль используется как закреплённое
         * визуальное состояние выбранного элемента.
         */
        setActiveInstant(!selected);
    }
}
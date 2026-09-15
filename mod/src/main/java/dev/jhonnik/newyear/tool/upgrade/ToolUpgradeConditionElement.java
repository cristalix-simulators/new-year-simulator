package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.util.Description;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToolUpgradeConditionElement extends Container {

    public static final V3 SIZE = new V3(524, 50);

    private static final String COMPLETED_ICON = "\uE0EB";
    private static final String UNCOMPLETED_ICON = "\uE0EC";

    public ToolUpgradeConditionElement(ToolUpgradeConditionView condition) {
        Description description = condition.getDescription();
        boolean completed = condition.isCompleted();

        Text nameText = new Text(getIcon(completed) + " §r" + description.getDisplayName())
                .setScale(1)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.LEFT);

        Text progressText = new Text(getProgressText(condition))
                .setScale(1)
                .setColor(completed ? Palette.GREEN : MinecraftColor.MINECRAFT_7)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.RIGHT);

        Container textRow = new Container()
                .setSize(new V3(SIZE.getX(), 16))
                .addChild(nameText, progressText);

        ProgressBar progressBar = new ProgressBar()
                .setSize(new V3(SIZE.getX(), 26))
                .setCarveSize(2)
                .setInset(2)
                .setText(getProgressPercent(condition.getProgress()));

        progressBar.getTextElement().setScale(1);
        progressBar.setColor(Palette.GREY_DARK_62);
        progressBar.getBar().setColor(getProgressColor(completed));
        progressBar.setProgressInstant(clamp(condition.getProgress()));

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .addChild(textRow, progressBar);

        setSize(SIZE);

        if (description.getInfo() != null && !description.getInfo().isEmpty()) {
            setTooltip(description.getInfo());
        }

        addChild(layout);
    }

    private static String getProgressText(ToolUpgradeConditionView condition) {
        String value = condition.getProgressText();
        if (value == null || value.isEmpty()) {
            return "Нет данных";
        }
        return value;
    }

    private static Color getProgressColor(boolean completed) {
        return completed ? Palette.GREEN : Palette.BLUE;
    }

    private static String getIcon(boolean completed) {
        return completed ? "§a" + COMPLETED_ICON : "§c" + UNCOMPLETED_ICON;
    }

    private static double clamp(double progress) {
        return Math.max(0.0, Math.min(1.0, progress));
    }

    private static String getProgressPercent(double progress) {
        int percent = (int) Math.round(clamp(progress) * 100);
        return percent + "%";
    }
}
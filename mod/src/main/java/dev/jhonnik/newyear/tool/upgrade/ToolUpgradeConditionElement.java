package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.util.Description;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToolUpgradeConditionElement
        extends Container {

    public static final V3 SIZE = new V3(414, 58);

    private static final String COMPLETED_ICON = "\uE0EB";
    private static final String UNCOMPLETED_ICON = "\uE0EC";

    public ToolUpgradeConditionElement(
            ToolUpgradeConditionView condition
    ) {
        Description description = condition.getDescription();
        boolean completed = condition.isCompleted();

        Text nameText = new Text(
                getIcon(completed)
                        + " §r"
                        + description.getDisplayName()
        )
                .setScale(1)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.TOP_LEFT);

        /*
         * Этот текст отображается постоянно справа
         * над прогресс-баром.
         *
         * Пример:
         * Деньги                           0 / 100
         */
        Text progressText = new Text(
                getProgressText(condition)
        )
                .setScale(1)
                .setColor(
                        completed
                                ? Palette.GREEN
                                : MinecraftColor.MINECRAFT_7
                )
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.TOP_RIGHT);

        Container textRow = new Container()
                .setSize(new V3(SIZE.getX(), 18))
                .addChild(
                        nameText,
                        progressText
                );

        ProgressBar progressBar = new ProgressBar()
                .setSize(new V3(SIZE.getX(), 28))
                .setCarveSize(2)
                .setInset(2)
                .setText("")
                .setPos(new V3(0, -2))
                .setOriginAndAlign(Relative.BOTTOM);

        /*
         * Цвет пустой части полосы.
         */
        progressBar.setColor(Palette.GREY_DARK_62);

        /*
         * Цвет заполненной части полосы.
         */
        progressBar.getBar().setColor(
                getProgressColor(completed)
        );

        progressBar.setProgressInstant(
                clamp(condition.getProgress())
        );

        setSize(SIZE);

        /*
         * Tooltip содержит только дополнительное описание.
         * Числовой прогресс в Tooltip не переносится.
         */
        if (description.getInfo() != null
                && !description.getInfo().isEmpty()) {
            setTooltip(description.getInfo());
        }

        addChild(
                textRow,
                progressBar
        );
    }

    private static String getProgressText(
            ToolUpgradeConditionView condition
    ) {
        String progressText = condition.getProgressText();

        if (progressText != null
                && !progressText.isEmpty()) {
            return progressText;
        }

        /*
         * Запасной вариант, если сервер не передал
         * отформатированные значения.
         */
        int percent = (int) Math.round(
                clamp(condition.getProgress()) * 100
        );

        return percent + " / 100";
    }

    private static Color getProgressColor(
            boolean completed
    ) {
        return completed
                ? Palette.GREEN
                : Palette.BLUE;
    }

    private static String getIcon(boolean completed) {
        return completed
                ? "§a" + COMPLETED_ICON
                : "§c" + UNCOMPLETED_ICON;
    }

    private static double clamp(double progress) {
        return Math.max(
                0.0,
                Math.min(1.0, progress)
        );
    }
}
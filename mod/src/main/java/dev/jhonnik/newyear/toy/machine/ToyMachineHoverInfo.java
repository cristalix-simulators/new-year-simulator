package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.util.TimeUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.concurrent.TimeUnit;

public class ToyMachineHoverInfo extends VerticalLayout {

    private static final String ACTION_TEXT = "\uE3FF §7Получить игрушку";

    private final Text nameText;
    private final Text stateText;
    private final Text actionText;

    public ToyMachineHoverInfo() {
        nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);

        stateText = new Text()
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

        addChild(nameText, stateText, actionText);
    }

    public void update(ToyMachineVisualData data) {
        nameText.setValue("§f" + data.getDisplayName());

        if (data.isPurchaseRequired()) {
            stateText.setValue("§eДоступ не куплен");
            actionText.setValue("\uE3FF §7Купить доступ");
            return;
        }

        long remainingMillis = Math.max(
                0L,
                data.getCooldownEndsAt() - System.currentTimeMillis()
        );

        stateText.setValue(
                remainingMillis == 0
                        ? "§aДоступно"
                        : "§7Будет доступно через §f"
                        + TimeUtils.formatDuration(
                        TimeUnit.MILLISECONDS,
                        remainingMillis
                )
        );

        actionText.setValue(ACTION_TEXT);
    }
}
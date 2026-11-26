package dev.jhonnik.newyear.tree;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public class TreeProgressHud extends VerticalLayout implements Bean {

    private final TopHudVisibility topHudVisibility;
    private final Text nameText;
    private final Text durabilityText;

    public TreeProgressHud(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;

        nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24)
                .setOriginAndAlign(Relative.CENTER);
        durabilityText = new Text()
                .setOriginAndAlign(Relative.CENTER);
        Text actionText = new Text(NewYearI18n.TREE_TREE_PROGRESS_HUD_TO_HARVEST).setOriginAndAlign(Relative.CENTER);

        setInset(14);
        setSpacing(8);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        addChild(nameText, durabilityText, actionText);
    }

    @Override
    public void init() {
        Overlay.add(this);

        MessageService.registerListener(TreeFocusPayload.class, TreeFocusPayload.CHANNEL, this::update);
    }

    private void update(TreeFocusPayload payload) {
        boolean visible = payload.isVisible();

        setEnabled(visible);
        topHudVisibility.setBlocked(TopHudBlocker.TREE_FOCUSED, visible);

        if (!visible) {
            return;
        }

        nameText.setValue(payload.getLevel() > 0
                ? SimulatorI18n.of(NewYearI18n.TREE_TREE_PROGRESS_HUD_NAME_WITH_LEVEL, payload.getDisplayName(), payload.getLevel())
                : SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, "§f", payload.getDisplayName()));
        durabilityText.setValue(
                SimulatorI18n.of(NewYearI18n.TREE_TREE_PROGRESS_HUD_DURABILITY, payload.getDurability(), payload.getMaxDurability()));
    }

}

package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.hover.HoverInfo;
import dev.matswuuu.simulator.i18n.SimulatorI18n;

public class TreeProgressHud implements Bean {

    private final HoverInfo hoverInfo;

    public TreeProgressHud(TopHudVisibility topHudVisibility) {
        hoverInfo = new HoverInfo()
                .setAction(NewYearI18n.TREE_TREE_PROGRESS_HUD_TO_HARVEST)
                .setShownListener(shown -> topHudVisibility.setBlocked(TopHudBlocker.TREE_FOCUSED, shown));
    }

    @Override
    public void init() {
        hoverInfo.register();

        MessageService.registerListener(TreeFocusPayload.class, TreeFocusPayload.CHANNEL, this::update);
    }

    private void update(TreeFocusPayload payload) {
        boolean visible = payload.isVisible();

        hoverInfo.setShown(visible);

        if (!visible) {
            return;
        }

        hoverInfo.setTitle(payload.getLevel() > 0
                ? SimulatorI18n.of(NewYearI18n.TREE_TREE_PROGRESS_HUD_NAME_WITH_LEVEL, payload.getDisplayName(), payload.getLevel())
                : SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, "§f", payload.getDisplayName()));
        hoverInfo.setDescription(
                SimulatorI18n.of(NewYearI18n.TREE_TREE_PROGRESS_HUD_DURABILITY, payload.getDurability(), payload.getMaxDurability()));
    }

}

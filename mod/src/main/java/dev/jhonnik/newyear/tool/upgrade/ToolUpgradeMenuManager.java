package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public final class ToolUpgradeMenuManager implements Bean {

    private final ToolUpgradeMenu menu =
            new ToolUpgradeMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                ToolUpgradeMenuPayload.class,
                NewYearChannel.OPEN_TOOL_UPGRADE_MENU,
                this::open
        );
    }

    private void open(ToolUpgradeMenuPayload payload) {
        String selectedUpgradeId = null;
        double scrollProgress = 0;

        boolean menuAlreadyOpened = Enginex.getCurrentScreen() == menu;

        boolean sameTool = menu.isShowingTool(payload.getTool().getName());

        if (menuAlreadyOpened && sameTool) {
            selectedUpgradeId = menu.getSelectedUpgradeId();

            scrollProgress = menu.getScrollProgress();
        }

        menu.setPayload(payload, selectedUpgradeId);

        menu.open();

        if (menuAlreadyOpened && sameTool) {
            menu.setScrollProgress(scrollProgress);
        }
    }
}
package dev.jhonnik.newyear.tool.donate;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;

public class ToolDonateProcessor implements DonateProcessor<NewYearPlayer, Void> {

    private final GameObjectService gameObjectService;
    private final ToolService toolService;
    private final ZoneToolService zoneToolService;

    public ToolDonateProcessor(GameObjectService gameObjectService, ToolService toolService, ZoneToolService zoneToolService) {
        this.gameObjectService = gameObjectService;
        this.toolService = toolService;
        this.zoneToolService = zoneToolService;
    }

    @Override
    public boolean supports(NewYearPlayer player, PurchaseData<Void> purchase) {
        return toolService.getDonateDefinition(purchase.id()).isPresent();
    }
    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied(NewYearI18n.TOOL_TOOL_DONATE_PROCESSOR_ONLY_ONE_TOOL);
        }

        ToolDefinition definition = toolService
                .getDonateDefinition(purchase.id())
                .orElse(null);

        if (definition == null) {
            return PurchaseStatus.denied(NewYearI18n.TOOL_TOOL_DONATE_PROCESSOR_TOOL_UNAVAILABLE);
        }

        if (player.hasTool(definition.getName())) {
            return PurchaseStatus.denied(
                    NewYearI18n.TOOL_TOOL_DONATE_PROCESSOR_ALREADY_OWNED
            );
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        ToolDefinition definition = toolService
                .getDonateDefinition(purchase.id())
                .orElseThrow(() -> new IllegalStateException("No tool configured for donation product: " + purchase.id()));

        Tool tool = player.getTool(definition.getName()).orElse(null);

        if (tool == null) {
            tool = gameObjectService.create(purchase.id());
            player.addTool(tool);
        }

        player.selectTool(tool.getCategory(), tool.getName());
        zoneToolService.refreshTool(player);
    }
}

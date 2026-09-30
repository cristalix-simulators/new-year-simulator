package dev.jhonnik.newyear.tool.donate;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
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
        return "legendary-shears".equals(purchase.id()) || "legendary-axe".equals(purchase.id());
    }

    @Override
    public PurchaseStatus canPurchase(NewYearPlayer player, PurchaseData<Void> purchase) {
        if (purchase.count() != 1) {
            return PurchaseStatus.denied("Можно купить только один инструмент");
        }

        if (player.hasTool(purchase.id())) {
            return PurchaseStatus.denied("У вас уже есть этот инструмент");
        }

        if (toolService.getDefinition(purchase.id()).isEmpty()) {
            return PurchaseStatus.denied("Инструмент временно недоступен");
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public void process(NewYearPlayer player, PurchaseData<Void> purchase) {
        Tool tool = player.getTool(purchase.id()).orElse(null);

        if (tool == null) {
            tool = gameObjectService.create(purchase.id());
            player.addTool(tool);
        }

        player.selectTool(tool.getCategory(), tool.getName());
        zoneToolService.refreshTool(player);
    }
}

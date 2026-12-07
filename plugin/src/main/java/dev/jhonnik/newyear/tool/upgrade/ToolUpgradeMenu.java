package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeDefinition;
import dev.jhonnik.newyear.tool.config.ToolUpgradeLevelDefinition;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Slf4j
public class ToolUpgradeMenu {

    private final ToolService toolService;
    private final ToolUpgradeViewFactory viewFactory;
    private final MessageService messageService;
    private final Consumer<NewYearPlayer> upgradeListener;

    public ToolUpgradeMenu(
            ToolService toolService,
            ToolUpgradeViewFactory viewFactory,
            MessageService messageService,
            Consumer<NewYearPlayer> upgradeListener
    ) {
        this.toolService = toolService;
        this.viewFactory = viewFactory;
        this.messageService = messageService;
        this.upgradeListener = upgradeListener;

        messageService.registerListener(
                NewYearChannel.BUY_TOOL_UPGRADE,
                BuyToolUpgradePayload.class,
                this::upgrade
        );
    }

    public void open(NewYearPlayer player, String toolName) {
        Tool tool = player.getTool(toolName).orElse(null);
        if (tool == null) return;

        ToolDefinition toolDefinition = toolService.getDefinition(toolName).orElse(null);

        if (toolDefinition == null) {
            log.warn(
                    "Cannot open tool upgrade menu: definition not found. playerId={}, toolName={}",
                    player.getId(),
                    toolName
            );
            return;
        }

        List<ToolUpgradeView> upgrades = viewFactory.createAll(player, tool);
        List<GameResource> balances = collectBalances(player, tool, toolDefinition);

        ToolUpgradeMenuPayload payload = new ToolUpgradeMenuPayload(tool, balances, upgrades);

        messageService.send(player.getPlayer(), NewYearChannel.OPEN_TOOL_UPGRADE_MENU, payload);
    }

    private List<GameResource> collectBalances(NewYearPlayer player, Tool tool, ToolDefinition toolDefinition) {
        Set<String> resourceNames = new LinkedHashSet<>();

        for (String upgradeId : toolDefinition.getUpgrades().keySet()) {
            ToolUpgradeDefinition upgrade = toolDefinition.getUpgrades().get(upgradeId);
            int currentLevel = tool.getUpgradeLevel(upgradeId);
            ToolUpgradeLevelDefinition nextlevel = upgrade.getNextLevel(currentLevel).orElse(null);

            if (nextlevel != null) {
                resourceNames.addAll(nextlevel.getCost().keySet());
            }
        }

        return resourceNames.stream()
                .map(player::requireResource)
                .toList();
    }

    private void upgrade(Player bukkitPlayer, BuyToolUpgradePayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload == null) return;

        String toolName = payload.getToolName();

        try {
            boolean upgraded = toolService.tryPurchaseUpgrade(
                    player,
                    toolName,
                    payload.getUpgradeId()
            );

            if (upgraded) {
                upgradeListener.accept(player);
            }
        } catch (RuntimeException e) {
            log.error(
                    "Failed to upgrade tool. playerId={}, toolName={}, upgradeId={}",
                    player.getId(),
                    toolName,
                    payload.getUpgradeId(),
                    e
            );
        }

        open(player, toolName);
    }

    public void openSelected(NewYearPlayer player, String category) {
        if (category == null) return;
        Tool tool = player.getSelectedTool(category).orElse(null);

        if (tool == null) {
            log.warn(
                    "Cannot open tool upgrade menu: no selected tool. playerId={}, category={}, selectedToolNames={}, tools={}",
                    player.getId(),
                    category,
                    player.getSelectedToolNames(),
                    player.getTools().keySet()
            );
            return;
        }

        open(player, tool.getName());
    }
}

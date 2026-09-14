package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.player.NewYearPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractToolUpgradeListener implements Listener {

    public static final String METADATA_KEY = "tool-upgrade-category";

    private final ToolUpgradeMenu toolUpgradeMenu;

    public PlayerFlexibleNpcInteractToolUpgradeListener(ToolUpgradeMenu toolUpgradeMenu) {
        this.toolUpgradeMenu = toolUpgradeMenu;
    }

    @EventHandler
    public void onInteract(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();

        if (!npc.hasMetadata(METADATA_KEY)) return;

        NewYearPlayer player = event.getPlayer().getBungeePlayer();

        if (player == null) return;

        String category = npc.getMetadata(METADATA_KEY);

        toolUpgradeMenu.openSelected(player,category);
    }
}

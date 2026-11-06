package dev.jhonnik.newyear.gift.upgrade.listener;

import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class GiftUpgradeNpcListener implements Listener {
    public static final String METADATA_KEY = "gift-upgrade-menu";

    private final GiftUpgradeService service;

    public GiftUpgradeNpcListener(GiftUpgradeService service) {
        this.service = service;
    }

    @EventHandler
    public void onInteract(PlayerFlexibleNpcInteractEvent event) {
        if (!event.getNpc().hasMetadata(METADATA_KEY)) return;

        NewYearPlayer player = event.getPlayer().getBungeePlayer();
        if (player == null) return;

        service.open(player);
    }
}

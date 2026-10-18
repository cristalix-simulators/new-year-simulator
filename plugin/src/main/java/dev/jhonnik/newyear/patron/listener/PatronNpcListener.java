package dev.jhonnik.newyear.patron.listener;

import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class PatronNpcListener implements Listener {

    public static final String METADATA_KEY = "patron-menu";

    private final PatronService patronService;

    public PatronNpcListener(PatronService patronService) {
        this.patronService = patronService;
    }

    @EventHandler
    public void onInteract(PlayerFlexibleNpcInteractEvent event) {
        if (!event.getNpc().hasMetadata(METADATA_KEY)) {
            return;
        }

        NewYearPlayer player = event.getPlayer().getBungeePlayer();

        if (player == null) {
            return;
        }

        patronService.open(player);
    }
}
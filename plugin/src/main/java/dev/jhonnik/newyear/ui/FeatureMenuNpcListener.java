package dev.jhonnik.newyear.ui;

import dev.matswuuu.message.MessageService;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class FeatureMenuNpcListener implements Listener {
    private final MessageService messageService;

    public FeatureMenuNpcListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @EventHandler
    public void onInteract(PlayerFlexibleNpcInteractEvent event) {
        if (event.getPlayer().getBungeePlayer() == null) return;
        if (event.getNpc().hasMetadata("fortune-wheel")) {
            messageService.send(event.getPlayer(), OpenFeatureMenuPayload.CHANNEL,
                    new OpenFeatureMenuPayload("fortune-wheel"));
        } else if (event.getNpc().hasMetadata("cats-menu")) {
            messageService.send(event.getPlayer(), OpenFeatureMenuPayload.CHANNEL,
                    new OpenFeatureMenuPayload("cats"));
        }
    }
}

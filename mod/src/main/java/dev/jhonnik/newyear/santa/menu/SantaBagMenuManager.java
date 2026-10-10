package dev.jhonnik.newyear.santa.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

import java.util.UUID;

public class SantaBagMenuManager implements Bean {

    private final SantaBagMenu menu = new SantaBagMenu();

    private UUID pendingOpen;
    private long lastOpenAt;

    @Override
    public void init() {
        MessageService.registerListener(
                SantaBagMenuPayload.class,
                SantaBagMenuPayload.CHANNEL,
                this::handlePayload
        );
    }

    public void requestOpen(String worldId) {
        long now = System.currentTimeMillis();

        if (now - lastOpenAt < 500) {
            return;
        }

        lastOpenAt = now;
        pendingOpen = UUID.randomUUID();

        try {
            MessageService.get().sendJson(
                    OpenSantaBagRequest.CHANNEL,
                    new OpenSantaBagRequest(pendingOpen, worldId)
            );
        } catch (RuntimeException e) {
            pendingOpen = null;
        }
    }

    private void handlePayload(SantaBagMenuPayload payload) {
        if (payload.getRequestId() == null) {
            return;
        }

        if (payload.getRequestId().equals(pendingOpen)) {
            pendingOpen = null;

            if (payload.getError() != null || !payload.isCanContribute() || Enginex.getScreen() != null) {
                return;
            }

            menu.setPayload(payload);
            menu.open();
            return;
        }

        if (menu.matches(payload.getRequestId())) {
            menu.handleResult(payload);
        }
    }
}

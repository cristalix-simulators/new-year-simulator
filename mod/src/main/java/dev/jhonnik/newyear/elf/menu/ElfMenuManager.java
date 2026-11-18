package dev.jhonnik.newyear.elf.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.math.RayTraceResult;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Mouse;

public final class ElfMenuManager implements Bean {

    private final ElfMenu menu = new ElfMenu();
    private boolean rightButtonWasDown;

    @Override
    public void init() {
        MessageService.registerListener(
                ElfMenuPayload.class,
                ElfMenuPayload.CHANNEL,
                this::handleState
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateEntityInteraction()
        );
    }

    private void handleState(ElfMenuPayload payload) {
        if (payload == null) {
            return;
        }

        boolean alreadyOpened = Enginex.getCurrentScreen() == menu;

        if (!alreadyOpened && !payload.isOpenMenu()) {
            return;
        }

        menu.setPayload(payload);

        if (!alreadyOpened) {
            menu.open();
        }

        if (!payload.isActionSuccessful() && payload.getMessage() != null && !payload.getMessage().isEmpty()) {
            menu.raiseError("§c" + TextUtil.getLocalizedText(payload.getMessage()));
        }
    }

    private void updateEntityInteraction() {
        boolean rightButtonDown = Mouse.isButtonDown(1);
        boolean clicked = rightButtonDown && !rightButtonWasDown;

        rightButtonWasDown = rightButtonDown;

        if (!clicked || Enginex.getCurrentScreen() != null || Enginex.getPlayer() == null) {
            return;
        }

        RayTraceResult hit = Enginex.getMinecraft().getMouseOver();

        if (hit == null || hit.getType() != RayTraceResult.Type.ENTITY || hit.getEntity() == null) {
            return;
        }

        MessageService.get().sendJson(
                OpenElfEntityMenuPayload.CHANNEL,
                new OpenElfEntityMenuPayload(hit.getEntity().getEntityId())
        );
    }
}
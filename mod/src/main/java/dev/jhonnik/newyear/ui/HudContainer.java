package dev.jhonnik.newyear.ui;

import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.gui.ingame.ChatScreen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.manager.InteractionManager;

/**
 * Holds a part of the HUD that is not drawn while a screen is open, the pause menu included; only the chat leaves it
 * where it is. It is not drawn over the player list and the debug screen either.
 */
public final class HudContainer extends Container {

    public HudContainer() {
        setSkipRenderWhenDebugInfoOpen(true);
        setSkipRenderWhenPlayerListOpen(true);
    }

    @Override
    public void transformAndRender(AbstractElement<?> parent, double partialTicks, double mouseX, double mouseY,
                                   boolean isInteractive, InteractionManager interactionManager) {
        Screen screen = Enginex.getScreen();
        if (screen == null || screen instanceof ChatScreen) {
            super.transformAndRender(parent, partialTicks, mouseX, mouseY, isInteractive, interactionManager);
        }
    }

}

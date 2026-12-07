package dev.jhonnik.newyear.event.common;

import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.gui.ingame.ChatScreen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.manager.InteractionManager;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

/**
 * A point on the screen that a part of the HUD hangs on. It comes and goes smoothly, and nothing of it is drawn while a
 * menu is open, the pause menu included; only the chat leaves the HUD where it is.
 */
public final class HudAnchor extends Container {

    private final double x;
    private boolean shown;

    public HudAnchor(V3 relative, double x, double y) {
        this.x = x;
        setSize(new V3(1, 1));
        setOriginAndAlign(relative);
        setPos(new V3(x, y));
        setSkipRenderWhenDebugInfoOpen(true);
        setSkipRenderWhenPlayerListOpen(true);
        setAlpha(0);
        setEnabled(false);
    }

    /**
     * The opened socials menu takes the right edge, the anchor moves left of it.
     */
    public void avoidSocials() {
        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? event.getOffset() : x));
    }

    /**
     * Keeps the anchor drawn over the player list, for a part of the HUD that is shown while the list is held.
     */
    public HudAnchor overPlayerList() {
        setSkipRenderWhenPlayerListOpen(false);
        return this;
    }

    /**
     * Puts the anchor on the screen, hidden until it is shown.
     */
    public void attach() {
        Enginex.getMinecraft().execute(() -> Overlay.add(this));
    }

    public void setShown(boolean visible) {
        if (visible == shown) {
            return;
        }
        shown = visible;
        if (visible) {
            setEnabled(true);
            ArenaElements.fade((Container) this, 1, null);
        } else {
            ArenaElements.fade((Container) this, 0, () -> {
                if (!shown) {
                    setEnabled(false);
                }
            });
        }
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

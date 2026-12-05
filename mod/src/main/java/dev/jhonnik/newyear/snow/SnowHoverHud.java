package dev.jhonnik.newyear.snow;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.hover.HoverInfo;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

public final class SnowHoverHud implements Bean {

    private final HoverInfo hoverInfo;
    private SnowFocusPayload focus;
    private Object world;
    private boolean shown;

    public SnowHoverHud(TopHudVisibility topHudVisibility) {
        hoverInfo = new HoverInfo()
                .setTitle(NewYearI18n.SNOW_HOVER_NAME)
                .setAction(NewYearI18n.SNOW_HOVER_HOLD)
                .setShownListener(visible -> topHudVisibility.setBlocked(TopHudBlocker.SNOW_HOVER, visible));
    }

    @Override
    public void init() {
        hoverInfo.register();
        MessageService.registerListener(SnowFocusPayload.class, SnowFocusPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> update(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> updateVisibility());
    }

    private void update(SnowFocusPayload payload) {
        world = Enginex.getMinecraft().getWorld();
        focus = payload.getLayers() > 0 ? payload : null;
        if (focus != null) {
            hoverInfo.setDescription(SimulatorI18n.of(NewYearI18n.SNOW_HOVER_HEALTH, focus.getHealth(), focus.getMaxHealth()));
        }
        updateVisibility();
    }

    private void updateVisibility() {
        Object currentWorld = Enginex.getMinecraft().getWorld();
        if (currentWorld != world) {
            world = currentWorld;
            focus = null;
        }
        boolean visible = world != null && focus != null && Enginex.getScreen() == null;
        if (shown != visible) {
            shown = visible;
            hoverInfo.setShown(visible);
        }
    }
}

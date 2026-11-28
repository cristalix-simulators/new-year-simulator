package dev.jhonnik.newyear.snow;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public final class SnowHoverHud extends VerticalLayout implements Bean {

    private final TopHudVisibility topHudVisibility;
    private final Text nameText = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1.24)
            .setOriginAndAlign(Relative.CENTER);
    private final Text healthText = new Text().setOriginAndAlign(Relative.CENTER);
    private final Text actionText = new Text().setOriginAndAlign(Relative.CENTER);
    private SnowFocusPayload focus;
    private Object world;

    public SnowHoverHud(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;
        setInset(14);
        setSpacing(8);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);
        addChild(nameText, healthText, actionText);
    }

    @Override
    public void init() {
        Overlay.add(this);
        MessageService.registerListener(SnowFocusPayload.class, SnowFocusPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> update(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> updateVisibility());
    }

    private void update(SnowFocusPayload payload) {
        world = Enginex.getMinecraft().getWorld();
        focus = payload.getLayers() > 0 ? payload : null;
        if (focus != null) {
            nameText.setValue(SimulatorI18n.of(NewYearI18n.SNOW_HOVER_NAME, focus.getLayers()));
            healthText.setValue(SimulatorI18n.of(NewYearI18n.SNOW_HOVER_HEALTH, focus.getHealth(), focus.getMaxHealth()));
            actionText.setValue(focus.isMining()
                    ? NewYearI18n.FLOWER_FLOWER_HOVER_INFO_HARVESTING
                    : NewYearI18n.SNOW_HOVER_HOLD);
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
        if (isEnabled() != visible) {
            setEnabled(visible);
            topHudVisibility.setBlocked(TopHudBlocker.SNOW_HOVER, visible);
        }
    }
}

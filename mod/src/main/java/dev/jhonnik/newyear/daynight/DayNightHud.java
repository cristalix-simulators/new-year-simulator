package dev.jhonnik.newyear.daynight;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

import java.util.concurrent.TimeUnit;

public class DayNightHud extends CarvedRectangle implements Bean {

    private static final double SIZE = 60;
    private static final double FILL_SIZE = 56;

    private final CarvedRectangle fill;

    private Image icon;
    private String currentTexturePath;
    private DayNightPhase phase;
    private long durationMillis;
    private long endsAtMillis;

    public DayNightHud() {
        setSize(new V3(SIZE, SIZE));
        setPos(new V3(-16, 16));
        setOriginAndAlign(Relative.TOP_RIGHT);
        setCarveSize(2);
        setColor(Palette.BLACK_86);
        setEnabled(false);

        fill = new CarvedRectangle()
                .setSize(new V3(FILL_SIZE, FILL_SIZE))
                .setPos(new V3(2, -2, -0.01))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .setCarveSize(1)
                .setColor(getPhaseColor());

        addChild(fill);
    }

    @Override
    public void init() {
        registerEvent(
                SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? -80 : -16)
        );

        Overlay.add(this);

        MessageService.registerListener(
                DayNightStatePayload.class,
                DayNightStatePayload.CHANNEL,
                this::updateState
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> {
                    updateFill();
                    updateVisibility();
                }
        );
    }

    private Color getPhaseColor() {
        return phase == DayNightPhase.DAY ? Palette.YELLOW_LIGHT_62 : Palette.BLUE_DARK_86;
    }

    private void updateState(DayNightStatePayload payload) {
        if (payload == null || payload.getPhase() == null || payload.getDurationMillis() <= 0) {
            phase = null;
            durationMillis = 0;
            endsAtMillis = 0;
            setEnabled(false);
            return;
        }

        phase = payload.getPhase();
        durationMillis = payload.getDurationMillis();
        endsAtMillis = System.currentTimeMillis() + Math.max(0L, payload.getRemainingMillis());

        fill.setColor(getPhaseColor());

        updateIcon(payload.getTexturePath());
        updateFill();
        updateVisibility();
    }

    private void updateVisibility() {
        setEnabled(phase != null && durationMillis > 0 && Enginex.getCurrentScreen() == null);
    }

    private void updateIcon(String texturePath) {
        if (texturePath == null || texturePath.isEmpty() || texturePath.equals(currentTexturePath)) {
            return;
        }

        if (icon != null) {
            removeChild(icon);
        }

        currentTexturePath = texturePath;
        icon = SimulatorTexture.image(SimulatorTexture.register(texturePath))
                .setSize(new V3(48, 48))
                .setPos(new V3(0, 0, -0.02))
                .setOriginAndAlign(Relative.CENTER);

        addChild(icon);
    }

    private void updateFill() {
        if (phase == null || durationMillis <= 0) {
            return;
        }

        long remaining = Math.max(0L, endsAtMillis - System.currentTimeMillis());
        double fraction = Math.min(1.0, (double) remaining / durationMillis);

        fill.setSizeY(FILL_SIZE * fraction);

        String phaseName = phase == DayNightPhase.DAY ? "День" : "Ночь";
        long displayMillis = ((remaining + 999) / 1000) * 1000;

        setTooltip(
                phaseName + "\nДо смены: "
                        + (displayMillis == 0
                        ? "0сек"
                        : TimeUtils.formatDuration(TimeUnit.MILLISECONDS, displayMillis)),
                true
        );
    }
}

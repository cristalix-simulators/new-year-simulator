package dev.jhonnik.newyear.daynight;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.StaticValueElement;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.util.TextUtil;

public class DayNightHud implements Bean {

    private final StaticValueElement<String> element =
            new StaticValueElement<String>("daynight", "", NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_TIME_UNTIL_CHANGE, true) {
        @Override
        public String formatValue(String value) {
            return value;
        }
    };

    private DayNightPhase phase;
    private long endsAtMillis;
    private String lastText;


    public DayNightHud() {
        element.updateValue("—");
        NewYearTooltips.text(element, this::getTooltipText, true);
    }

    public ValueElement<String> getElement() {
        return element;
    }

    @Override
    public void init() {
        MessageService.registerListener(
                DayNightStatePayload.class,
                DayNightStatePayload.CHANNEL,
                this::updateState
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateTime()
        );


    }

    private void updateState(DayNightStatePayload payload) {
        if (payload == null || payload.getPhase() == null || payload.getDurationMillis() <= 0) {
            phase = null;
            endsAtMillis = 0;
            setText("—");
            return;
        }

        phase = payload.getPhase();
        endsAtMillis = System.currentTimeMillis() + Math.max(0L, payload.getRemainingMillis());

        updateTime();
    }

    private void updateTime() {
        if (phase == null) {
            return;
        }

        long remainingSeconds = Math.max(0L, (endsAtMillis - System.currentTimeMillis() + 999) / 1000);

        long minutes = remainingSeconds / 60;
        long seconds = remainingSeconds % 60;

        String phaseName = phase == DayNightPhase.DAY ? NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_DAY : NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_NIGHT;
        String time = String.format("%02d:%02d", minutes, seconds);

        String emoji = phase == DayNightPhase.DAY ? "\uE3A2" : "\uE0AF";
        setText(emoji + " " + TextUtil.getLocalizedText(phaseName) + " " + time);
    }

    private String getTooltipText() {
        if (phase == null) {
            return NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_TIME_UNKNOWN;
        }
        long seconds = Math.max(0L, (endsAtMillis - System.currentTimeMillis() + 999) / 1000);
        return SimulatorI18n.of(NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_UNTIL_PHASE, (phase==DayNightPhase.DAY?NewYearI18n.DAYNIGHT_NIGHT_GENITIVE:NewYearI18n.DAYNIGHT_DAY_GENITIVE), String.format("%02d:%02d",seconds/60,seconds%60));
    }

    private void setText(String text) {
        if (!text.equals(lastText)) {
            element.updateValue(text);
            lastText = text;
        }
    }

    @Override
    public void destroy() {
        phase = null;
    }
}

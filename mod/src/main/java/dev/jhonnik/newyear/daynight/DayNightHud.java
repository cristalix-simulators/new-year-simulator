package dev.jhonnik.newyear.daynight;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

public class DayNightHud implements Bean {

    private final ValueElement<String> element =
            new ValueElement<String>("daynight", "", "Время до смены дня и ночи", true) {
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
            element.setTooltip("Время дня и ночи пока неизвестно", true);
            return;
        }

        phase = payload.getPhase();
        endsAtMillis = System.currentTimeMillis()
                + Math.max(0L, payload.getRemainingMillis());

        updateTime();
    }

    private void updateTime() {
        if (phase == null) {
            return;
        }

        long remainingSeconds = Math.max(0L, (endsAtMillis - System.currentTimeMillis() + 999) / 1000);

        long minutes = remainingSeconds / 60;
        long seconds = remainingSeconds % 60;

        String phaseName = phase == DayNightPhase.DAY ? "День" : "Ночь";
        String nextPhase = phase == DayNightPhase.DAY ? "ночи" : "дня";
        String time = String.format("%02d:%02d", minutes, seconds);

        String emoji = phase == DayNightPhase.DAY ? "\uE3A2" : "\uE0AF";
        setText(emoji + " " + phaseName + " " + time);
        element.setTooltip("До наступления " + nextPhase + ": " + time, true);
    }

    private void setText(String text) {
        if (!text.equals(lastText)) {
            element.updateValue(text);
            lastText = text;
        }
    }
}
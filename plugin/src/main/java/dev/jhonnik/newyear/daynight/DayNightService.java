package dev.jhonnik.newyear.daynight;

import dev.jhonnik.newyear.daynight.config.DayNightConfig;
import dev.matswuuu.config.ConfigSupplier;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class DayNightService {

    private final ConfigSupplier<DayNightConfig> config;

    private DayNightPhase currentPhase;
    private long phaseEndsAtMillis;
    private long phaseDurationMillis;
    private long nightSequence;
    private final List<Consumer<DayNightPhase>> phaseChangeListeners = new ArrayList<>();

    public DayNightService(ConfigSupplier<DayNightConfig> config) {
        this.config = config;
        setPhase(DayNightPhase.DAY);
    }

    public void tick() {
        long now = System.currentTimeMillis();

        while (now >= phaseEndsAtMillis) {
            if (currentPhase == DayNightPhase.DAY) {
                currentPhase = DayNightPhase.NIGHT;
            } else {
                currentPhase = DayNightPhase.DAY;
            }

            if (currentPhase == DayNightPhase.NIGHT) {
                nightSequence++;
            }

            long nextPhaseStartedAt = phaseEndsAtMillis;

            phaseDurationMillis = getConfiguredDurationMillis(currentPhase);

            phaseEndsAtMillis = nextPhaseStartedAt + phaseDurationMillis;

            notifyPhaseChanged();
        }
    }

    public void addPhaseChangeListener(Consumer<DayNightPhase> listener) {
        phaseChangeListeners.add(Objects.requireNonNull(listener));
    }

    private void notifyPhaseChanged() {
        for (Consumer<DayNightPhase> listener : phaseChangeListeners) {
            listener.accept(currentPhase);
        }
    }

    public void setPhase(DayNightPhase phase) {
        DayNightPhase previousPhase = currentPhase;

        currentPhase = Objects.requireNonNull(phase);
        phaseDurationMillis = getConfiguredDurationMillis(phase);
        phaseEndsAtMillis = System.currentTimeMillis() + phaseDurationMillis;

        if (previousPhase == DayNightPhase.DAY && phase == DayNightPhase.NIGHT) {
            nightSequence++;
        }

        if (previousPhase != null && previousPhase != currentPhase) {
            notifyPhaseChanged();
        }
    }

    public DayNightPhase getCurrentPhase() {
        tick();
        return currentPhase;
    }

    public long getNightSequence() {
        tick();
        return nightSequence;
    }

    public boolean isNight() {
        return getCurrentPhase() == DayNightPhase.NIGHT;
    }

    public long getPhaseDurationMillis() {
        tick();
        return phaseDurationMillis;
    }

    public long getRemainingMillis() {
        tick();
        return Math.max(0L, phaseEndsAtMillis - System.currentTimeMillis());
    }

    public long getElapsedMillis() {
        tick();
        return Math.min(
                phaseDurationMillis,
                Math.max(0L, phaseDurationMillis - (phaseEndsAtMillis - System.currentTimeMillis()))
        );
    }
    private long getConfiguredDurationMillis(DayNightPhase phase) {
        DayNightConfig currentConfig = config.get();

        return phase == DayNightPhase.DAY
                ? currentConfig.getDayDuration().toMillis()
                : currentConfig.getNightDuration().toMillis();
    }
}

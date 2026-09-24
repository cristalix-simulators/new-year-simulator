package dev.jhonnik.newyear.daynight;

import dev.jhonnik.newyear.daynight.config.DayNightConfig;
import dev.matswuuu.config.ConfigSupplier;

import java.time.Duration;
import java.util.Objects;

public class DayNightService {

    private final ConfigSupplier<DayNightConfig> config;

    private DayNightPhase currentPhase;
    private long phaseEndsAtMillis;
    private long phaseDurationMillis;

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

            long nextPhaseStartedAt = phaseEndsAtMillis;
            phaseDurationMillis = getConfiguredDurationMillis(currentPhase);
            phaseEndsAtMillis = nextPhaseStartedAt + phaseDurationMillis;
        }
    }

    public void setPhase(DayNightPhase phase) {
        currentPhase = Objects.requireNonNull(phase);
        phaseDurationMillis = getConfiguredDurationMillis(phase);
        phaseEndsAtMillis = System.currentTimeMillis() + phaseDurationMillis;
    }

    public DayNightPhase getCurrentPhase() {
        tick();
        return currentPhase;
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

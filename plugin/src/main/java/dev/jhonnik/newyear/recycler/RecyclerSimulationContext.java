package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.LinkedHashMap;
import java.util.Map;

public class RecyclerSimulationContext {

    private final long resumeAt;
    private final boolean processingEnabled;
    private final Map<String, BigNumber> production = new LinkedHashMap<>();

    public RecyclerSimulationContext(long resumeAt, boolean processingEnabled) {
        this.resumeAt = resumeAt;
        this.processingEnabled = processingEnabled;
    }

    public long getResumeAt() {
        return resumeAt;
    }

    public boolean isProcessingEnabled() {
        return processingEnabled;
    }

    public void recordOutput(String name, int level) {
        String key = name + ":" + level;
        production.computeIfAbsent(key, ignored -> new BigNumber()).add(1);
    }

    public Map<String, BigNumber> getProduction() {
        return production;
    }
}

package dev.jhonnik.newyear.elf;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Data
public class ElfWorkforceState {

    private double energy;
    private boolean energyLocked;

    private UUID lastScheduledElfId;

    private boolean initialized;
    private long lastSimulationAt;

    private Map<String, ElfLocationState> locations = new LinkedHashMap<>();

    public ElfLocationState getLocation(String worldId) {
        if (locations == null) {
            locations = new LinkedHashMap<>();
        }

        return locations.computeIfAbsent(worldId, ignored -> new ElfLocationState());
    }
}
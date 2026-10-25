package dev.jhonnik.newyear.flower.harvest;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FlowerHarvestStatePayload {

    public static final String CHANNEL = "sim:fl-harvest-state";

    private UUID flowerId;
    private boolean harvesting;
    private double harvestProgress;
    private long remainingMillis;
}

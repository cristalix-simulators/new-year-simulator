package dev.jhonnik.newyear.flower.harvest;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlowerHarvestPayload {

    public static final String CHANNEL = "sim:flower-harvest";

    private UUID flowerId;
    private boolean harvesting;
}

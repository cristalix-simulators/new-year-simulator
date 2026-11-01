package dev.jhonnik.newyear.flower;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlowerBloomPayload {

    public static final String CHANNEL = "sim:flower-bloom";

    private boolean active;
    private UUID flowerId;

    public static FlowerBloomPayload hidden() {
        return new FlowerBloomPayload(false, null);
    }
}

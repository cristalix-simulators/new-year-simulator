package dev.jhonnik.newyear.abuse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Cross-realm state of the abuse feature, authoritative copy lives in the abuse service.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseSnapshot {

    /**
     * Running abuse id, {@code null} when none is running.
     */
    private String abuseId;
    private long startTime;
    private long endTime;
    private UUID initiator;

    /**
     * Epoch millis until which no new abuse may start.
     */
    private long cooldownUntil;
    private int queueSize;

    public boolean active() {
        return abuseId != null && System.currentTimeMillis() < endTime;
    }

}

package dev.jhonnik.newyear.abuse;

import java.util.Map;
import java.util.HashMap;
import lombok.Data;
import org.bson.codecs.pojo.annotations.BsonId;

import java.util.UUID;

/**
 * Persisted abuse service state, a single document.
 */
@Data
public class AbuseStateData {

    @BsonId
    private String id;
    private String runningAbuseId;
    private long startTime;
    private long endTime;
    private UUID initiator;
    private long cooldownUntil;
    private String pendingAbuseId;
    private UUID pendingPlayer;
    private long rollEnd;
    private boolean arenaSeen;
    /**
     * Event id to the number of its arenas that are running.
     */
    private Map<String, Integer> activeArenas = new HashMap<>();

}

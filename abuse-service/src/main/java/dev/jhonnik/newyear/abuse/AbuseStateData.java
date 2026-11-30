package dev.jhonnik.newyear.abuse;

import lombok.Data;
import org.bson.codecs.pojo.annotations.BsonId;

import java.util.ArrayList;
import java.util.List;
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
    private List<UUID> queue = new ArrayList<>();

}

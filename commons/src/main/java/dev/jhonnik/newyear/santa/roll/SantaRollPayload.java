package dev.jhonnik.newyear.santa.roll;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SantaRollPayload {

    public static final String CHANNEL = "nye:santa-roll";

    private UUID requestId;
    private UUID dropId;

    private String title;
    private long durationMillis;
    private long resultDurationMillis;

    private List<SantaRollEntry> entries;
    private String winnerId;

    private String error;
}
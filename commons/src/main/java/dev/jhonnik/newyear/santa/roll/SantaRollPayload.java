package dev.jhonnik.newyear.santa.roll;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("dropId")
    private UUID dropId;

    @SerializedName("title")
    private String title;
    @SerializedName("durationMillis")
    private long durationMillis;
    @SerializedName("resultDurationMillis")
    private long resultDurationMillis;

    @SerializedName("entries")
    private List<SantaRollEntry> entries;
    @SerializedName("winnerId")
    private String winnerId;

    @SerializedName("error")
    private String error;
}
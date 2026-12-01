package dev.jhonnik.newyear.abuse;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Server to client: offers to register for the event of a running arena abuse.
 * {@code remainingMillis <= 0} withdraws the offer.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseInvitePayload {

    public static final String CHANNEL = "sim:abuse-invite";

    @SerializedName("eventId")
    private String eventId;
    @SerializedName("title")
    private String title;
    @SerializedName("description")
    private String description;
    @SerializedName("remainingMillis")
    private long remainingMillis;
    /**
     * Whether the player is registered, so the card offers to leave instead of to join.
     */
    @SerializedName("registered")
    private boolean registered;
    /**
     * How many players are on the list. Anybody can register, there is no limit.
     */
    @SerializedName("registeredCount")
    private int registeredCount;
    /**
     * Picture on top of the card, 512x256. Empty or {@code null} means no picture.
     */
    @SerializedName("banner")
    private String banner;

}

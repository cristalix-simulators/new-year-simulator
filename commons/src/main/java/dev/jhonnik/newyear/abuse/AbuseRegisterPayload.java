package dev.jhonnik.newyear.abuse;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Client to server: the player pressed the key of the invite, to register for the arena or to leave the list.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseRegisterPayload {

    public static final String CHANNEL = "sim:abuse-register";

    @SerializedName("eventId")
    private String eventId;
    @SerializedName("register")
    private boolean register;

}

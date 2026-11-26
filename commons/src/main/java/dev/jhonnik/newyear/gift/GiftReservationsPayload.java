package dev.jhonnik.newyear.gift;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class GiftReservationsPayload {

    public static final String CHANNEL = "nye:gift-reservations";

    @SerializedName("playerId")
    private UUID playerId;
    @SerializedName("giftIds")
    private Set<UUID> giftIds;
}

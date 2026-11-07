package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftCraftFinishedPayload {

    @SerializedName("sessionId")
    private UUID sessionId;
    @SerializedName("gift")
    private Gift gift;
}
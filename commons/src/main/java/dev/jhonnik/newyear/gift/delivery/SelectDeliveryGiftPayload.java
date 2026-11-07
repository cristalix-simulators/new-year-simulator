package dev.jhonnik.newyear.gift.delivery;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SelectDeliveryGiftPayload {

    public static final String CHANNEL = "sim:g-dlv-select";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("giftId")
    private UUID giftId;
}

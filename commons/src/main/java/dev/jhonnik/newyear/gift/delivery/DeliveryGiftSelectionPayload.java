package dev.jhonnik.newyear.gift.delivery;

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
public class DeliveryGiftSelectionPayload {

    public static final String CHANNEL = "sim:g-dlv-selection";

    @SerializedName("requestId")
    private UUID requestId;

    @SerializedName("success")
    private boolean success;
    @SerializedName("message")
    private String message;
    @SerializedName("gift")
    private Gift gift;
}

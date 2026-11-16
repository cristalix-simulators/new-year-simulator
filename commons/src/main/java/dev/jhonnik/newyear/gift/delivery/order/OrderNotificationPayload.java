package dev.jhonnik.newyear.gift.delivery.order;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderNotificationPayload {
    public static final String CHANNEL = "nye:order-notification";

    @SerializedName("message")
    private String message;
    @SerializedName("keyCode")
    private int keyCode;
}

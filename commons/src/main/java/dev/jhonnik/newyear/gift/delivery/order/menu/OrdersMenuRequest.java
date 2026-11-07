package dev.jhonnik.newyear.gift.delivery.order.menu;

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
public class OrdersMenuRequest {

    public static final String CHANNEL = "sim:orders-request";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("action")
    private Action action;
    @SerializedName("cursor")
    private String cursor;

    public enum Action {
        @SerializedName("ACTIVE") ACTIVE,
        @SerializedName("HISTORY") HISTORY
    }
}
package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.NewYearChannel;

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

    public static final String CHANNEL = NewYearChannel.CHANNEL_ORDERS_REQUEST;

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("action")
    private Action action;

    public enum Action {
        @SerializedName("ACTIVE") ACTIVE
    }
}

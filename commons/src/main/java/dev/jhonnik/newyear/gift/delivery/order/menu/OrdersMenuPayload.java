package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class OrdersMenuPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_ORDERS_MENU;

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("open")
    private boolean open;
    @SerializedName("night")
    private boolean night;

    @SerializedName("active")
    private List<DeliveryOrderView> active = new ArrayList<>();

    @SerializedName("error")
    private String error;
}

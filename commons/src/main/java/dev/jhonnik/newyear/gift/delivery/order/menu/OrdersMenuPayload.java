package dev.jhonnik.newyear.gift.delivery.order.menu;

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

    public static final String CHANNEL = "sim:orders-menu";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("open")
    private boolean open;
    @SerializedName("night")
    private boolean night;

    @SerializedName("active")
    private List<DeliveryOrderView> active = new ArrayList<>();

    @SerializedName("historyPage")
    private boolean historyPage;
    @SerializedName("history")
    private List<DeliveryOrderView> history = new ArrayList<>();
    @SerializedName("historyTotal")
    private long historyTotal;
    @SerializedName("historyCursor")
    private String historyCursor;
    @SerializedName("hasMoreHistory")
    private boolean hasMoreHistory;

    @SerializedName("error")
    private String error;
}
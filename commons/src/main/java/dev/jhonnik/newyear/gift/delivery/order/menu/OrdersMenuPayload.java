package dev.jhonnik.newyear.gift.delivery.order.menu;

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

    private UUID requestId;
    private boolean open;
    private boolean night;

    private List<DeliveryOrderView> active = new ArrayList<>();

    private boolean historyPage;
    private List<DeliveryOrderView> history = new ArrayList<>();
    private long historyTotal;
    private String historyCursor;
    private boolean hasMoreHistory;

    private String error;
}
package dev.jhonnik.newyear.gift.delivery.order.menu;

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

    private UUID requestId;
    private Action action;
    private String cursor;

    public enum Action {
        ACTIVE,
        HISTORY
    }
}
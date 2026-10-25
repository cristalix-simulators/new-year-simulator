package dev.jhonnik.newyear.gift.delivery;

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

    private UUID requestId;

    private boolean success;
    private String message;
    private Gift gift;
}

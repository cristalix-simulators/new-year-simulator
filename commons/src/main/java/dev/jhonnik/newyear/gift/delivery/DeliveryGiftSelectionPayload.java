package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryGiftSelectionPayload {

    public static final String CHANNEL = "sim:g-dlv-selection";

    private UUID requestId;

    private boolean success;
    private String message;
    private Gift gift;
}

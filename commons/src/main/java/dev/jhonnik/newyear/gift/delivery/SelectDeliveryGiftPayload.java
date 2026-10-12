package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SelectDeliveryGiftPayload {

    public static final String CHANNEL = "sim:g-dlv-select";

    private UUID requestId;
    private UUID giftId;
}

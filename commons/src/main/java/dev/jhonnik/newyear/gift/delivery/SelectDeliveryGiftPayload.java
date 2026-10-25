package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SelectDeliveryGiftPayload {

    public static final String CHANNEL = "sim:g-dlv-select";

    private UUID requestId;
    private UUID giftId;
}

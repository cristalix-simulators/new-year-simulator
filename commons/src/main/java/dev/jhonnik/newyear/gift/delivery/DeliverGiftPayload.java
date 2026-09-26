package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliverGiftPayload {

    public static final String CHANNEL = "sim: deliver-gift";
    private UUID markerId;
    private UUID giftId;
}

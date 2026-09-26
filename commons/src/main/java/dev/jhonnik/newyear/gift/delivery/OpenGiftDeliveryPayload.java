package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenGiftDeliveryPayload {

    public static final String CHANNEL = "sim:open-gift-deliv";
    private UUID markerId;
    private List<Gift> gifts;
}

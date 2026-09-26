package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftDeliveryResultPayload {

    public static final String CHANNEL = "sim:gift-deliv-res";
    private boolean success;
    private String message;
}

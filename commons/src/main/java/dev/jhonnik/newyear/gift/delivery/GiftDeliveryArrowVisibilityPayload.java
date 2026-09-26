package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftDeliveryArrowVisibilityPayload {

    public static final String CHANNEL = "sim:gift-arr-visib";

    private boolean hidden;
}
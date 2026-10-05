package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.Gift;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
public class GiftUpgradeOfferView {

    private String id;
    private UUID sourceGiftId;
    private Gift preview;

    private double chance;
}
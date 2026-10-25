package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.Gift;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftUpgradeOfferView {

    private String id;
    private UUID sourceGiftId;
    private Gift preview;

    private double chance;
}
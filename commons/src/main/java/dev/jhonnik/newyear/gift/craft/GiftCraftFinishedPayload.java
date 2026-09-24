package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftCraftFinishedPayload {

    private UUID sessionId;
    private Gift gift;
    private int storageFreeSlots;
}
package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftStoragePayload {

    private List<Gift> gifts = new ArrayList<>();

    private int storageCapacity;
    private int inventoryCount;
    private int inventoryLimit;
}
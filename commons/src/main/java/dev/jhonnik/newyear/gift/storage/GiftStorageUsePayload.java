package dev.jhonnik.newyear.gift.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftStorageUsePayload {

    public static final String CHANNEL = "sim:gift-storage-use";

    private UUID storageId;
}
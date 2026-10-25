package dev.jhonnik.newyear.gift.storage;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftStorageUsePayload {

    public static final String CHANNEL = "sim:gift-storage-use";

    private UUID storageId;
}
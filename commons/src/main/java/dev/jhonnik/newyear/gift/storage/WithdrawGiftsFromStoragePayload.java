package dev.jhonnik.newyear.gift.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WithdrawGiftsFromStoragePayload {

    private Set<UUID> giftIds = new HashSet<>();
}
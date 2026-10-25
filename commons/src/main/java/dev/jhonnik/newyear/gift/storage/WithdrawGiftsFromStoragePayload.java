package dev.jhonnik.newyear.gift.storage;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WithdrawGiftsFromStoragePayload {

    private Set<UUID> giftIds = new HashSet<>();
}
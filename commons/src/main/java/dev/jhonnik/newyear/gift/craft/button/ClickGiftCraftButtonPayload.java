package dev.jhonnik.newyear.gift.craft.button;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClickGiftCraftButtonPayload {

    private UUID buttonId;
}
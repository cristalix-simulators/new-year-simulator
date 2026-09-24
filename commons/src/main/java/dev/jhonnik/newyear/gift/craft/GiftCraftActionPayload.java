package dev.jhonnik.newyear.gift.craft;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftCraftActionPayload {

    private UUID sessionId;
    private GiftCraftAction action;

    private String paperName;
    private UUID toyId;
    private int wrappingStep = -1;
}
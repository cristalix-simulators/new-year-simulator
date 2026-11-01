package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.GiftWrapping;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftCraftActionPayload {

    private UUID sessionId;
    private UUID requestId;
    private GiftCraftAction action;

    private String paperName;
    private UUID toyId;
    private int wrappingStep = -1;
    private GiftWrapping wrapping;
    private double inputX;
    private double inputZ;
    private double progress;
    private double pressure;

    public GiftCraftActionPayload(UUID sessionId, GiftCraftAction action, String paperName, UUID toyId, int wrappingStep) {
        this(sessionId, action, paperName, toyId, wrappingStep, null);
    }

    public GiftCraftActionPayload(UUID sessionId, GiftCraftAction action, String paperName, UUID toyId, int wrappingStep, GiftWrapping wrapping) {
        this.sessionId = sessionId;
        this.action = action;
        this.paperName = paperName;
        this.toyId = toyId;
        this.wrappingStep = wrappingStep;
        this.wrapping = wrapping;
    }
}

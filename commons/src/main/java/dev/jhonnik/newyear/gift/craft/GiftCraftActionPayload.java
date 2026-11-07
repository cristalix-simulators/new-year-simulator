package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftCraftActionPayload {

    @SerializedName("sessionId")
    private UUID sessionId;
    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("action")
    private GiftCraftAction action;

    @SerializedName("paperName")
    private String paperName;
    @SerializedName("toyId")
    private UUID toyId;
    @SerializedName("wrappingStep")
    private int wrappingStep = -1;
    @SerializedName("inputX")
    private double inputX;
    @SerializedName("inputZ")
    private double inputZ;
    @SerializedName("progress")
    private double progress;
    @SerializedName("pressure")
    private double pressure;

    public GiftCraftActionPayload(UUID sessionId, GiftCraftAction action, String paperName, UUID toyId, int wrappingStep) {
        this.sessionId = sessionId;
        this.action = action;
        this.paperName = paperName;
        this.toyId = toyId;
        this.wrappingStep = wrappingStep;
    }
}

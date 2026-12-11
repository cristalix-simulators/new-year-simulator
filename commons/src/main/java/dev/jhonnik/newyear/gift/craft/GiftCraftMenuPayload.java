package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.sleigh.SleighPayload;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftCraftMenuPayload {

    @SerializedName("sessionId")
    private UUID sessionId;
    @SerializedName("requestId")
    private UUID requestId;

    @SerializedName("stationLevel")
    private int stationLevel;
    @SerializedName("stage")
    private GiftCraftStage stage;

    @SerializedName("selectedPaper")
    private WrappingPaper selectedPaper;
    @SerializedName("selectedToy")
    private Toy selectedToy;

    @SerializedName("completedWrappingSteps")
    private int completedWrappingSteps;
    @SerializedName("assemblyPage")
    private int assemblyPage;
    @SerializedName("pageComplete")
    private boolean pageComplete;

    @SerializedName("assetBaseUrl")
    private String assetBaseUrl;

    @SerializedName("selectedWrapping")
    private GiftWrapping selectedWrapping;
    @SerializedName("assembly")
    private GiftAssemblySettings assembly;
    @SerializedName("stampElapsedMillis")
    private long stampElapsedMillis;
    @SerializedName("feedback")
    private String feedback;

    /** The orders that wait for a gift, sent while the components are chosen, null otherwise. */
    @SerializedName("orders")
    private List<SleighPayload.OrderView> orders;
}

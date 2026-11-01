package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.GiftWrapping;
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

    private UUID sessionId;
    private UUID requestId;

    private int stationLevel;
    private GiftCraftStage stage;

    private List<WrappingPaper> availablePapers;
    private List<Toy> availableToys;

    private WrappingPaper selectedPaper;
    private Toy selectedToy;

    private int completedWrappingSteps;
    private int assemblyPage;
    private boolean pageComplete;

    private int storageFreeSlots;
    private int storageCapacity;

    private String assetBaseUrl;

    private GiftWrapping selectedWrapping;
    private GiftAssemblySettings assembly;
    private long stampElapsedMillis;
    private String feedback;
}

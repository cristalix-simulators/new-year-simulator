package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftCraftMenuPayload {

    private UUID sessionId;

    private int stationLevel;
    private GiftCraftStage stage;

    private List<WrappingPaper> availablePapers;
    private List<Toy> availableToys;

    private WrappingPaper selectedPaper;
    private Toy selectedToy;
    private Gift previewGift;

    private int completedWrappingSteps;
    private int wrappingStepCount;

    private int storageFreeSlots;
    private int storageCapacity;

    private String assetBaseUrl;

    private Map<Rarity, String> wrappingSpritesheets;
    private int wrappingFrameCount;
    private String wrappingFrameLayout;
}
package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import lombok.Data;

import java.util.UUID;

@Data
public class GiftCraftSession {

    private UUID id;
    private UUID playerId;
    private UUID responseRequestId;

    private int stationLevel;
    private GiftCraftStage stage = GiftCraftStage.COMPONENTS;

    private WrappingPaper reservedPaper;
    private Toy reservedToy;

    private Gift previewGift;
    private GiftWrapping wrapping = GiftWrapping.CLASSIC;

    private int completedWrappingSteps;
    private int assemblyPage;
    private GiftAssemblySettings settings;
    private long pageStartedAtMillis;
    private long actionAvailableAtMillis;
    private String feedback;
}

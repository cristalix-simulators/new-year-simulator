package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import lombok.Data;

import java.util.UUID;

@Data
public class GiftCraftSession {

    private UUID id;
    private UUID playerId;

    private int stationLevel;
    private GiftCraftStage stage = GiftCraftStage.PAPER;

    private WrappingPaper reservedPaper;
    private Toy reservedToy;

    private Gift previewGift;

    private int completedWrappingSteps;
}
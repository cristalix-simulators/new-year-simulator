package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftCraftItemsPayload {

    private UUID sessionId;
    private UUID requestId;
    private Category category;

    // Request
    private Rarity rarity;
    private int offset;

    // Response
    private int totalCount;
    private List<WrappingPaper> papers;
    private List<Toy> toys;

    public enum Category {
        PAPER,
        TOY
    }
}

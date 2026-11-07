package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("sessionId")
    private UUID sessionId;
    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("category")
    private Category category;

    // Request
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("offset")
    private int offset;

    // Response
    @SerializedName("totalCount")
    private int totalCount;
    @SerializedName("papers")
    private List<WrappingPaper> papers;
    @SerializedName("toys")
    private List<Toy> toys;

    public enum Category {
        @SerializedName("PAPER") PAPER,
        @SerializedName("TOY") TOY
    }
}

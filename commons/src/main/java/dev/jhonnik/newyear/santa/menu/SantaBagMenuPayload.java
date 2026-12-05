package dev.jhonnik.newyear.santa.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SantaBagMenuPayload {

    public static final String CHANNEL = "nye:santa-bag-menu";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("worldId")
    private String worldId;

    @SerializedName("gifts")
    private List<Gift> gifts;
    @SerializedName("reservedGiftIds")
    private Set<UUID> reservedGiftIds;

    @SerializedName("progress")
    private int progress;
    @SerializedName("target")
    private int target;
    @SerializedName("giftWeights")
    private Map<Rarity, Integer> giftWeights;
    @SerializedName("acceptedCount")
    private int acceptedCount;

    @SerializedName("canContribute")
    private boolean canContribute;
    @SerializedName("error")
    private String error;
}
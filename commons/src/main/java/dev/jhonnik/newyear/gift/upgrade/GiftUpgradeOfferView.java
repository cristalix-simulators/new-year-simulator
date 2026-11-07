package dev.jhonnik.newyear.gift.upgrade;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.Gift;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftUpgradeOfferView {

    @SerializedName("id")
    private String id;
    @SerializedName("sourceGiftId")
    private UUID sourceGiftId;
    @SerializedName("preview")
    private Gift preview;

    @SerializedName("chance")
    private double chance;
}
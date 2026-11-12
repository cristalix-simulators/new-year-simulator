package dev.jhonnik.newyear.elf;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Data;

import java.util.EnumSet;
import java.util.Set;

@Data
public class ElfGiftSettings {

    @SerializedName("rareFirst")
    private boolean rareFirst;
    @SerializedName("bestBonusFirst")
    private boolean bestBonusFirst;
    @SerializedName("allowedRarities")
    private Set<Rarity> allowedRarities = EnumSet.allOf(Rarity.class);

    public ElfGiftSettings copy() {
        ElfGiftSettings copy = new ElfGiftSettings();
        copy.setRareFirst(rareFirst);
        copy.setBestBonusFirst(bestBonusFirst);
        Set<Rarity> rarities = EnumSet.noneOf(Rarity.class);
        if (allowedRarities == null) {
            rarities.addAll(EnumSet.allOf(Rarity.class));
        } else {
            for (Rarity rarity : allowedRarities) {
                if (rarity != null) {
                    rarities.add(rarity);
                }
            }
        }
        copy.setAllowedRarities(rarities);
        return copy;
    }
}

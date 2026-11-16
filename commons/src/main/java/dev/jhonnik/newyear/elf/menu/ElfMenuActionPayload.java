package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.elf.ElfSection;
import dev.jhonnik.newyear.elf.ElfUpgradeType;
import dev.jhonnik.newyear.elf.ElfGiftSettings;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfMenuActionPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_ELF_MENU_ACTION;

    @SerializedName("action")
    private ElfMenuAction action;
    @SerializedName("worldId")
    private String worldId;
    @SerializedName("section")
    private ElfSection section;
    @SerializedName("slotIndex")
    private int slotIndex;
    @SerializedName("upgradeType")
    private ElfUpgradeType upgradeType;
    @SerializedName("paused")
    private boolean paused;
    @SerializedName("giftSettings")
    private ElfGiftSettings giftSettings;

    public static ElfMenuActionPayload close() {
        ElfMenuActionPayload payload = new ElfMenuActionPayload();
        payload.setAction(ElfMenuAction.CLOSE);
        return payload;
    }
}

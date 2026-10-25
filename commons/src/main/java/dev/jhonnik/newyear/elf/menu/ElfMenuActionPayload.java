package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import dev.jhonnik.newyear.elf.ElfUpgradeType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfMenuActionPayload {

    public static final String CHANNEL = "sim:elf-menu-action";

    private ElfMenuAction action;
    private String worldId;
    private ElfSection section;
    private int slotIndex;
    private ElfUpgradeType upgradeType;
    private boolean paused;

    public static ElfMenuActionPayload close() {
        ElfMenuActionPayload payload = new ElfMenuActionPayload();
        payload.setAction(ElfMenuAction.CLOSE);
        return payload;
    }
}
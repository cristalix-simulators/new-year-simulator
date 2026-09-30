package dev.jhonnik.newyear.elf;

import lombok.Data;

@Data
public class ElfSlotState {

    private int index;
    private boolean purchased;

    private ElfState elf;

    public ElfSlotState() {
    }

    public ElfSlotState(int index) {
        this.index = index;
    }

    public boolean isOccupied() {
        return elf != null;
    }
}
package dev.jhonnik.newyear.elf;

import lombok.Data;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Data
public class ElfLocationState {

    private Map<ElfSection, List<ElfSlotState>> sections = new EnumMap<>(ElfSection.class);

    public List<ElfSlotState> getSlots(ElfSection section) {
        if (sections == null) {
            sections = new EnumMap<>(ElfSection.class);
        }

        return sections.computeIfAbsent(section, ignored -> new ArrayList<>());
    }
}

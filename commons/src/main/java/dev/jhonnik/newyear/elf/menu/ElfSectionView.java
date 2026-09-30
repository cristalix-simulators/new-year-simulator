package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ElfSectionView {

    private ElfSection section;
    private String displayName;
    private String elfDisplayName;
    private String elfDescription;
    private int resourceLevel;
    private List<ElfSlotView> slots;
}
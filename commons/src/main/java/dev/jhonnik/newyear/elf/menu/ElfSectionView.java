package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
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
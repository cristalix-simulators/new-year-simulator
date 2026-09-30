package dev.jhonnik.newyear.elf.menu;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ElfLocationView {

    private String worldId;
    private String displayName;

    private boolean available;

    private List<ElfSectionView> sections;
}
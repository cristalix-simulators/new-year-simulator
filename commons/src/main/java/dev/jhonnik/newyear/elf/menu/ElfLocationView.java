package dev.jhonnik.newyear.elf.menu;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfLocationView {

    private String worldId;
    private String displayName;

    private boolean available;

    private List<ElfSectionView> sections;
}
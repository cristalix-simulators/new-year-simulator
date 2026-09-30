package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.elf.config.ElfSectionConfig;

public record ElfWorker(
        String worldId,
        ElfSection section,
        ElfSlotState slot,
        ElfState elf,
        ElfSectionConfig sectionConfig
) {
}
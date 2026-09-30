package dev.jhonnik.newyear.elf.config;

import dev.jhonnik.newyear.elf.ElfSection;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.EnumMap;
import java.util.Map;

@Data
public class ElfLocationConfig {

    @NotBlank
    private String worldId;

    private boolean enabled = true;

    @Valid
    @NotEmpty
    private Map<ElfSection, ElfSectionConfig> sections = new EnumMap<>(ElfSection.class);

    public ElfSectionConfig requireSection(ElfSection section) {
        ElfSectionConfig result = sections.get(section);

        if (result == null) {
            throw new IllegalStateException(
                    "Elf section is not configured: worldId="
                            + worldId
                            + ", section="
                            + section
            );
        }

        return result;
    }
}

package dev.jhonnik.newyear.elf.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ElfMenuConfig {

    @NotBlank
    private String backgroundPath;
}
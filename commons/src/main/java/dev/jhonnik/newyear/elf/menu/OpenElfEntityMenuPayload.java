package dev.jhonnik.newyear.elf.menu;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenElfEntityMenuPayload {

    public static final String CHANNEL = "sim:elf-entity-menu";

    private int entityId;
}
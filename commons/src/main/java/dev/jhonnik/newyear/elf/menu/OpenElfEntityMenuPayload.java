package dev.jhonnik.newyear.elf.menu;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OpenElfEntityMenuPayload {

    public static final String CHANNEL = "sim:elf-entity-menu";

    private int entityId;
}
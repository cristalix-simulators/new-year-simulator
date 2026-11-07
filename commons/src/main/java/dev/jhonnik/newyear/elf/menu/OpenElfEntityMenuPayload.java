package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("entityId")
    private int entityId;
}
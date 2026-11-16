package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.NewYearChannel;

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

    public static final String CHANNEL = NewYearChannel.CHANNEL_ELF_ENTITY_MENU;

    @SerializedName("entityId")
    private int entityId;
}

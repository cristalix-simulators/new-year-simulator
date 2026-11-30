package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A donate product of the elf menu. The id comes from the server config, the client only needs the role to know
 * which button and text to show, and whether the player already owns it.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ElfDonateProduct {

    @SerializedName("productId")
    private String productId;
    @SerializedName("role")
    private Role role;
    @SerializedName("owned")
    private boolean owned;

    public enum Role {
        @SerializedName("OFFLINE_WORK") OFFLINE_WORK,
        @SerializedName("TIRELESS") TIRELESS,
        @SerializedName("EXTRA_ENERGY") EXTRA_ENERGY,
        @SerializedName("FAST_ENERGY_RECOVERY") FAST_ENERGY_RECOVERY,
        @SerializedName("EXTRA_SLOT") EXTRA_SLOT
    }

}

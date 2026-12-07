package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.elf.ElfSection;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class ElfSectionView {

    @SerializedName("section")
    private ElfSection section;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("elfDisplayName")
    private String elfDisplayName;
    @SerializedName("elfDescription")
    private String elfDescription;
    @SerializedName("resourceLevel")
    private int resourceLevel;
    @SerializedName("slots")
    private List<ElfSlotView> slots;
}
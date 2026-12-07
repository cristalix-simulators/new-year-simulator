package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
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
public class ElfLocationView {

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("displayName")
    private String displayName;

    @SerializedName("available")
    private boolean available;

    @SerializedName("sections")
    private List<ElfSectionView> sections;
}
package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.elf.ElfUpgradeType;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class ElfUpgradeView {

    @SerializedName("type")
    private ElfUpgradeType type;

    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;

    @SerializedName("currentLevel")
    private int currentLevel;
    @SerializedName("maximumLevel")
    private int maximumLevel;

    @SerializedName("currentValue")
    private double currentValue;
    @SerializedName("nextValue")
    private Double nextValue;

    @SerializedName("nextCost")
    private BigNumber nextCost;
}
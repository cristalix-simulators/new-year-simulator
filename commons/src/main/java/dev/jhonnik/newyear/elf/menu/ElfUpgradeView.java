package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfUpgradeType;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfUpgradeView {

    private ElfUpgradeType type;

    private String displayName;
    private String description;

    private int currentLevel;
    private int maximumLevel;

    private double currentValue;
    private Double nextValue;

    private BigNumber nextCost;
}
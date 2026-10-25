package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfMenuPayload {

    public static final String CHANNEL = "sim:elf-menu-state";

    private boolean openMenu;

    private boolean actionSuccessful;
    private String message;
    private String backgroundPath;

    private String currencyResourceName;
    private BigNumber currencyBalance;

    private double energy;
    private double maximumEnergy;
    private double regenerationPerMinute;

    private boolean energyLocked;
    private double restartThreshold;

    private List<ElfLocationView> locations;
    private List<String> availableDonateProducts;

    private String selectedWorldId;
    private ElfSection selectedSection;
    private int selectedSlotIndex = -1;
}
package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.elf.ElfSection;
import dev.matswuuu.simulator.number.BigNumber;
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
public class ElfMenuPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_ELF_MENU_STATE;

    @SerializedName("openMenu")
    private boolean openMenu;

    @SerializedName("actionSuccessful")
    private boolean actionSuccessful;
    @SerializedName("message")
    private String message;
    @SerializedName("backgroundPath")
    private String backgroundPath;

    @SerializedName("currencyResourceName")
    private String currencyResourceName;
    @SerializedName("currencyBalance")
    private BigNumber currencyBalance;

    @SerializedName("energy")
    private double energy;
    @SerializedName("maximumEnergy")
    private double maximumEnergy;
    @SerializedName("regenerationPerMinute")
    private double regenerationPerMinute;

    @SerializedName("energyLocked")
    private boolean energyLocked;
    @SerializedName("restartThreshold")
    private double restartThreshold;

    @SerializedName("locations")
    private List<ElfLocationView> locations;
    @SerializedName("donateProducts")
    private List<ElfDonateProduct> donateProducts;

    @SerializedName("selectedWorldId")
    private String selectedWorldId;
    @SerializedName("selectedSection")
    private ElfSection selectedSection;
    @SerializedName("selectedSlotIndex")
    private int selectedSlotIndex = -1;
}

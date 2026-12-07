package dev.jhonnik.newyear.elf.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.elf.ElfActionType;
import dev.jhonnik.newyear.elf.ElfSlotType;
import dev.jhonnik.newyear.elf.ElfStatus;
import dev.jhonnik.newyear.elf.ElfGiftSettings;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class ElfSlotView {

    @SerializedName("index")
    private int index;

    @SerializedName("type")
    private ElfSlotType type;
    @SerializedName("purchased")
    private boolean purchased;
    @SerializedName("available")
    private boolean available;
    @SerializedName("occupied")
    private boolean occupied;

    @SerializedName("slotPurchaseCost")
    private BigNumber slotPurchaseCost;
    @SerializedName("elfPurchaseCost")
    private BigNumber elfPurchaseCost;

    @SerializedName("elfId")
    private UUID elfId;

    @SerializedName("storedResources")
    private Map<String, BigNumber> storedResources;
    @SerializedName("storedAmount")
    private BigNumber storedAmount;

    @SerializedName("status")
    private ElfStatus status;
    @SerializedName("paused")
    private boolean paused;

    @SerializedName("actionType")
    private ElfActionType actionType;
    @SerializedName("actionStartedAt")
    private long actionStartedAt;
    @SerializedName("actionFinishesAt")
    private long actionFinishesAt;

    @SerializedName("efficiency")
    private double efficiency;
    @SerializedName("capacity")
    private double capacity;

    @SerializedName("cycleDurationMillis")
    private long cycleDurationMillis;
    @SerializedName("deliveryDurationMillis")
    private long deliveryDurationMillis;

    @SerializedName("energyPerCycle")
    private double energyPerCycle;

    @SerializedName("upgrades")
    private List<ElfUpgradeView> upgrades;

    @SerializedName("mapX")
    private int mapX;
    @SerializedName("mapY")
    private int mapY;
    @SerializedName("slotTexturePath")
    private String slotTexturePath;
    @SerializedName("giftSettings")
    private ElfGiftSettings giftSettings;
}

package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfActionType;
import dev.jhonnik.newyear.elf.ElfSlotType;
import dev.jhonnik.newyear.elf.ElfStatus;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ElfSlotView {

    private int index;

    private ElfSlotType type;
    private boolean purchased;
    private boolean available;
    private boolean occupied;

    private BigNumber slotPurchaseCost;
    private BigNumber elfPurchaseCost;

    private UUID elfId;

    private Map<String, BigNumber> storedResources;
    private BigNumber storedAmount;

    private ElfStatus status;
    private boolean paused;

    private ElfActionType actionType;
    private long actionStartedAt;
    private long actionFinishesAt;

    private double efficiency;
    private double capacity;

    private long cycleDurationMillis;
    private long deliveryDurationMillis;

    private double energyPerCycle;

    private List<ElfUpgradeView> upgrades;

    private int mapX;
    private int mapY;
    private String slotTexturePath;
}
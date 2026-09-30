package dev.jhonnik.newyear.elf.config;

import dev.jhonnik.newyear.elf.ElfUpgradeType;
import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Data
public class ElfSectionConfig {

    private boolean enabled = true;

    @NotBlank
    private String displayName;

    @NotBlank
    private String elfDisplayName;

    @NotBlank
    private String elfDescription;

    @NotBlank
    private String depositPoint;

    @NotBlank
    private String idleAnimation;

    @NotBlank
    private String walkAnimation;

    @NotBlank
    private String workAnimation;

    @Min(1)
    private int resourceLevel = 1;

    @Min(1)
    private int regularSlots = 2;

    @DecimalMin(value = "0.0", inclusive = false)
    private double energyPerCycle;

    @DecimalMin(value = "0.0", inclusive = false)
    private double initialEfficiency = 1;

    @DecimalMin(value = "0.0", inclusive = false)
    private double initialCapacity = 5;

    @NotNull
    @DurationMin(millis = 100)
    private Duration initialCycleDuration = Duration.ofSeconds(10);

    @NotNull
    @DurationMin(millis = 100)
    private Duration initialDeliveryDuration = Duration.ofSeconds(30);

    @NotEmpty
    private List<@NotNull BigNumber> elfPurchaseCosts = new ArrayList<>();

    private List<@NotNull BigNumber> slotPurchaseCosts = new ArrayList<>();

    @Valid
    @NotEmpty
    private List<@NotNull ElfSlotConfig> slots = new ArrayList<>();


    public ElfSlotConfig requireSlot(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) {
            throw new IllegalStateException("Elf slot visual is not configured: " + slotIndex);
        }

        ElfSlotConfig slot = slots.get(slotIndex);
        if (slot == null) {
            throw new IllegalStateException("Elf slot visual is null: " + slotIndex);
        }

        return slot;
    }

    @Valid
    @NotEmpty
    private Map<ElfUpgradeType, ElfUpgradeConfig> upgrades = new EnumMap<>(ElfUpgradeType.class);

    public ElfUpgradeConfig requireUpgrade(ElfUpgradeType type) {
        ElfUpgradeConfig result = upgrades.get(type);

        if (result == null) {
            throw new IllegalStateException("Elf upgrade is not configured: " + type);
        }

        return result;
    }

    public BigNumber requireElfPurchaseCost(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= elfPurchaseCosts.size()) {
            throw new IllegalStateException(
                    "Elf purchase cost is not configured: " + slotIndex
            );
        }

        return elfPurchaseCosts.get(slotIndex).copy();
    }

    public BigNumber requireSlotPurchaseCost(int slotIndex) {
        if (!isRegularSlot(slotIndex)) {
            throw new IllegalStateException("Elf slot is not purchasable: " + slotIndex);
        }

        if (slotIndex >= slotPurchaseCosts.size()) {
            throw new IllegalStateException("Elf slot cost is not configured: " + slotIndex);
        }

        return slotPurchaseCosts.get(slotIndex).copy();
    }

    public int getTotalSlots(int donateSlots) {
        if (donateSlots < 0) {
            throw new IllegalArgumentException("Donate slot count cannot be negative");
        }

        return regularSlots + donateSlots;
    }

    public boolean isRegularSlot(int slotIndex) {
        return slotIndex >= 0 && slotIndex < regularSlots;
    }

    public boolean isDonateSlot(int slotIndex, int donateSlotCount) {
        return slotIndex >= regularSlots && slotIndex < regularSlots + donateSlotCount;
    }

}

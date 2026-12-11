package dev.jhonnik.newyear.gift.sleigh.config;

import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SleighConfig {

    private boolean enabled = true;

    @Min(1)
    private int orderSlots = 3;

    /** Each upgrade raises the order slots to its value, in this order. */
    @NotNull
    private List<@Valid @NotNull SlotUpgrade> slotUpgrades = new ArrayList<>();

    @Min(1)
    private int minimumOrderSeconds = 300;

    @Min(1)
    private int maximumOrderSeconds = 600;

    @DecimalMin("0.0")
    private double orderBonus = 0.30;

    @DecimalMin("0.0")
    private double namedOrderBonus = 0.60;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double namedOrderChance = 0.35;

    @DecimalMin("0.0")
    private double starBonus = 0.15;

    /** Only a regular order can ask for the rarity of its toy. */
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double toyRarityStarChance = 0.5;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double conditionStarChance = 0.5;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double weightStarChance = 0.5;

    @NotEmpty
    private List<@NotNull ToyCondition> starConditions = new ArrayList<>(List.of(ToyCondition.WORN, ToyCondition.EXCELLENT));

    /** Kilograms. */
    @DecimalMin("0.1")
    private double minimumStarWeight = 0.6;

    @DecimalMin("0.1")
    private double maximumStarWeight = 1.2;

    @DecimalMin("0.0")
    private double flightBonusPerDelivery = 0.10;

    @DecimalMin("0.0")
    private double regularFlightBonus = 0.10;

    @DecimalMin(value = "0.0", inclusive = false)
    @DecimalMax("1.0")
    private double handInShare = 0.7;

    @DecimalMin("0.0")
    private double maximumFlightBonus = 0.50;

    @NotBlank
    private String fastOrdersPerkId = "fast-order-refresh";

    @DecimalMin("1.0")
    private double fastOrdersMultiplier = 2;

    @DecimalMin("1.0")
    private double fuelCapacity = 100;

    /** Each level replaces the previous value; the tank level sets the capacity itself. */
    @NotNull
    private List<@Valid @NotNull UpgradeLevel> capacityUpgrades = new ArrayList<>();

    @NotNull
    private List<@Valid @NotNull UpgradeLevel> efficiencyUpgrades = new ArrayList<>();

    @NotNull
    private List<@Valid @NotNull UpgradeLevel> speedUpgrades = new ArrayList<>();

    @NotNull
    private List<@Valid @NotNull UpgradeLevel> precisionUpgrades = new ArrayList<>();

    @DecimalMin("0.01")
    private double fuelPerWood = 10;

    @DecimalMin("0.001")
    private double fuelPerBlock = 0.02;

    @DecimalMin("0.1")
    private double blocksPerSecond = 10;

    @DecimalMin("4.0")
    private double altitude = 14;

    @DecimalMin("1.0")
    private double obstacleClearance = 3;

    @Min(1000)
    private long windowMillis = 3000;

    @Min(0)
    @Max(5000)
    private long maxLatencyMillis = 1500;

    @DecimalMin("0.01")
    @DecimalMax("0.5")
    private double targetWidth = 0.18;

    @Min(10)
    private int maximumFlightSeconds = 180;

    @DecimalMin("0.5")
    private double cameraHeight = 7.5;

    @DecimalMin("1.0")
    private double cameraSide = 6;

    @NotBlank
    private String stationPoint = "sleigh";
    private double modelYaw = 180;

    @NotNull
    @Size(min = 3, max = 3)
    private double[] riderOffset = {-8, -2, 9};

    @Valid
    @NotNull
    private ModelDisplay model;

    @Valid
    private ModelDisplay stationModel;

    @AssertTrue(message = "Invalid sleigh order interval")
    public boolean isOrderIntervalValid() {
        return minimumOrderSeconds <= maximumOrderSeconds;
    }

    @AssertTrue(message = "Invalid star weight range")
    public boolean isStarWeightValid() {
        return minimumStarWeight <= maximumStarWeight;
    }

    @AssertTrue(message = "Each slot upgrade must add slots")
    public boolean isSlotUpgradesValid() {
        if (slotUpgrades == null) {
            return true;
        }
        int slots = orderSlots;
        for (SlotUpgrade upgrade : slotUpgrades) {
            if (upgrade == null || upgrade.getSlots() <= slots
                    || upgrade.getCost() == null || upgrade.getCost().lessThan(BigNumber.ZERO)) {
                return false;
            }
            slots = upgrade.getSlots();
        }
        return true;
    }

    @AssertTrue(message = "Each tank upgrade must enlarge the tank")
    public boolean isCapacityUpgradesValid() {
        if (capacityUpgrades == null) {
            return true;
        }
        double capacity = fuelCapacity;
        for (UpgradeLevel level : capacityUpgrades) {
            if (level == null || level.getValue() <= capacity || !level.isCostValid()) {
                return false;
            }
            capacity = level.getValue();
        }
        return true;
    }

    @AssertTrue(message = "Each fuel use upgrade must lower the fuel use, staying above zero")
    public boolean isEfficiencyUpgradesValid() {
        if (efficiencyUpgrades == null) {
            return true;
        }
        double use = 1;
        for (UpgradeLevel level : efficiencyUpgrades) {
            if (level == null || level.getValue() >= use || level.getValue() <= 0 || !level.isCostValid()) {
                return false;
            }
            use = level.getValue();
        }
        return true;
    }

    @AssertTrue(message = "Each speed upgrade must raise the speed")
    public boolean isSpeedUpgradesValid() {
        return growing(speedUpgrades, Double.MAX_VALUE);
    }

    @AssertTrue(message = "Each drop zone upgrade must widen the zone, at most to the whole window")
    public boolean isPrecisionUpgradesValid() {
        return growing(precisionUpgrades, 1 / targetWidth);
    }

    private static boolean growing(List<UpgradeLevel> levels, double limit) {
        if (levels == null) {
            return true;
        }
        double multiplier = 1;
        for (UpgradeLevel level : levels) {
            if (level == null || level.getValue() <= multiplier || level.getValue() > limit || !level.isCostValid()) {
                return false;
            }
            multiplier = level.getValue();
        }
        return true;
    }

    @Data
    public static class UpgradeLevel {

        private double value;

        @NotNull
        private BigNumber cost;

        boolean isCostValid() {
            return cost != null && !cost.lessThan(BigNumber.ZERO);
        }
    }

    @Data
    public static class SlotUpgrade {

        @Min(1)
        private int slots;

        @NotNull
        private BigNumber cost;
    }
}

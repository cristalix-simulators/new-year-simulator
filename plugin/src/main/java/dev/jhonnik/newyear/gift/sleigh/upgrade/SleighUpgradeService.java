package dev.jhonnik.newyear.gift.sleigh.upgrade;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.sleigh.CraftDeliveryState;
import dev.jhonnik.newyear.gift.sleigh.SleighUpgradeType;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.gift.sleigh.order.SleighOrderService;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;

import java.util.List;

/**
 * The upgrades bought for money at the sleigh: more order slots, a bigger fuel tank, a lower fuel use, a faster
 * flight and a wider drop zone. Each one is bought level by level, in the order of its config list.
 */
public final class SleighUpgradeService {

    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final SleighOrderService orders;

    public SleighUpgradeService(ConfigSupplier<GiftDeliveryConfig> config, SleighOrderService orders) {
        this.config = config;
        this.orders = orders;
    }

    /**
     * What the upgrade sets now: the fuel capacity for the tank, the share of the base fuel use for the fuel use,
     * the multiplier of the speed or of the drop zone for the others. Without a level it is the base.
     */
    public double value(NewYearPlayer player, SleighUpgradeType type) {
        int level = level(player, type);
        return level == 0 ? base(type) : levels(type).get(level - 1).getValue();
    }

    /**
     * The bonus a value gives over the base, as the menu shows it: extra fuel for the tank, the fuel saved for the
     * fuel use, the speed or the width added for the others.
     */
    public double bonus(SleighUpgradeType type, double value) {
        return type == SleighUpgradeType.EFFICIENCY ? 1 - value : value - base(type);
    }

    public int level(NewYearPlayer player, SleighUpgradeType type) {
        return Math.min(bought(player.getCraftDelivery(), type), maximumLevel(type));
    }

    public int maximumLevel(SleighUpgradeType type) {
        if (type == SleighUpgradeType.SLOTS) {
            List<SleighConfig.SlotUpgrade> upgrades = settings().getSlotUpgrades();
            return upgrades == null ? 0 : upgrades.size();
        }
        return levels(type).size();
    }

    /** The next level of an upgrade other than the slots, null at the maximum. */
    public SleighConfig.UpgradeLevel next(NewYearPlayer player, SleighUpgradeType type) {
        List<SleighConfig.UpgradeLevel> levels = levels(type);
        int level = level(player, type);
        return level < levels.size() ? levels.get(level) : null;
    }

    public boolean canAfford(NewYearPlayer player, BigNumber cost) {
        return cost != null && !player.requireResource(NewYearResource.MONEY).getValue().lessThan(cost);
    }

    public void buy(NewYearPlayer player, SleighUpgradeType type) {
        if (type == null) {
            throw new MenuException(NewYearI18n.SLEIGH_UPGRADE_MAXIMUM);
        }
        CraftDeliveryState state = player.getCraftDelivery();
        if (type == SleighUpgradeType.SLOTS) {
            SleighConfig.SlotUpgrade upgrade = orders.nextSlotUpgrade(player);
            pay(player, upgrade == null ? null : upgrade.getCost());
            state.setSlotUpgrades(state.getSlotUpgrades() + 1);
            NotificationService.success(player, NewYearI18n.SLEIGH_SLOTS_UPGRADED, upgrade.getSlots());
            return;
        }
        SleighConfig.UpgradeLevel next = next(player, type);
        pay(player, next == null ? null : next.getCost());
        int level = level(player, type) + 1;
        switch (type) {
            case CAPACITY -> state.setCapacityUpgrades(level);
            case EFFICIENCY -> state.setEfficiencyUpgrades(level);
            case SPEED -> state.setSpeedUpgrades(level);
            case PRECISION -> state.setPrecisionUpgrades(level);
            default -> throw new IllegalStateException("Unexpected upgrade " + type);
        }
        NotificationService.success(player, switch (type) {
            case CAPACITY -> NewYearI18n.SLEIGH_CAPACITY_UPGRADED;
            case EFFICIENCY -> NewYearI18n.SLEIGH_EFFICIENCY_UPGRADED;
            case SPEED -> NewYearI18n.SLEIGH_SPEED_UPGRADED;
            default -> NewYearI18n.SLEIGH_PRECISION_UPGRADED;
        }, level);
    }

    private void pay(NewYearPlayer player, BigNumber cost) {
        if (cost == null) {
            throw new MenuException(NewYearI18n.SLEIGH_UPGRADE_MAXIMUM);
        }
        if (!canAfford(player, cost)) {
            throw new MenuException(NewYearI18n.SLEIGH_UPGRADE_NOT_ENOUGH_MONEY);
        }
        player.subtractResource(NewYearResource.MONEY, cost);
    }

    private double base(SleighUpgradeType type) {
        return type == SleighUpgradeType.CAPACITY ? settings().getFuelCapacity() : 1;
    }

    private static int bought(CraftDeliveryState state, SleighUpgradeType type) {
        return switch (type) {
            case SLOTS -> state.getSlotUpgrades();
            case CAPACITY -> state.getCapacityUpgrades();
            case EFFICIENCY -> state.getEfficiencyUpgrades();
            case SPEED -> state.getSpeedUpgrades();
            case PRECISION -> state.getPrecisionUpgrades();
        };
    }

    private List<SleighConfig.UpgradeLevel> levels(SleighUpgradeType type) {
        SleighConfig settings = settings();
        List<SleighConfig.UpgradeLevel> levels = switch (type) {
            case CAPACITY -> settings.getCapacityUpgrades();
            case EFFICIENCY -> settings.getEfficiencyUpgrades();
            case SPEED -> settings.getSpeedUpgrades();
            case PRECISION -> settings.getPrecisionUpgrades();
            case SLOTS -> throw new IllegalArgumentException("Slot upgrades have their own levels");
        };
        return levels == null ? List.of() : levels;
    }

    private SleighConfig settings() {
        return config.get().getSleigh();
    }
}

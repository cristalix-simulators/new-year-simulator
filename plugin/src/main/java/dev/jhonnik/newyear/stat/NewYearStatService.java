package dev.jhonnik.newyear.stat;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.friend.FriendBoostService;
import dev.matswuuu.simulator.abuse.AbuseClientService;
import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.concurrent.ThreadLocalRandom;

public class NewYearStatService {

    private final BoosterService boosterService;
    private final FriendBoostService friendBoostService;
    private final AbuseClientService abuseService;

    public NewYearStatService(BoosterService boosterService, FriendBoostService friendBoostService, AbuseClientService abuseService) {
        this.boosterService = boosterService;
        this.friendBoostService = friendBoostService;
        this.abuseService = abuseService;
    }

    public BigNumber getMultiplier(SimulatorPlayer player, String statName) {
        BigNumber baseMultiplier = player.getStatValue(statName);

        BigNumber boosterMultiplier = new BigNumber(1);

        for (Booster booster : boosterService.getRunningBoosters()) {
            if (!statName.equals(booster.getBuff())) {
                continue;
            }

            if (booster.getType() == Booster.Type.LOCAL && !player.getId().equals(booster.getBuyer())) {
                continue;
            }

            baseMultiplier = baseMultiplier.subtract(new BigNumber(booster.getValue()));

            boosterMultiplier = boosterMultiplier.multiply(booster.getValue());
        }

        return baseMultiplier
                .multiply(boosterMultiplier)
                .multiply(friendBoostService.getMultiplier(player.getId(), statName))
                .multiply(abuseService.getMultiplier(statName));
    }

    public double getMultiplierAsDouble(SimulatorPlayer player, String statName) {
        return getMultiplier(player, statName).toDouble();
    }

    public double getPositiveMultiplier(SimulatorPlayer player, String statName) {
        double multiplier = getMultiplierAsDouble(player, statName);

        if (!Double.isFinite(multiplier) || multiplier <= 0) {
            throw new IllegalStateException("Invalid stat multiplier: " + statName + "=" + multiplier);
        }

        return multiplier;
    }

    public long getDurationMillis(SimulatorPlayer player, long baseDurationMillis, String statName) {
        if (baseDurationMillis <= 0) {
            throw new IllegalArgumentException("Duration must be positive");
        }

        double duration = baseDurationMillis / getPositiveMultiplier(player, statName);

        return Math.max(1L, (long) Math.ceil(duration));
    }

    public BigNumber applyBonus(SimulatorPlayer player, BigNumber baseAmount, String statName) {
        return baseAmount.multiply(getMultiplier(player, statName));
    }

    public int applyDiscreteBonus(SimulatorPlayer player, int baseAmount, String statName) {
        if (baseAmount <= 0) {
            return 0;
        }

        double amount = baseAmount * Math.max(
                0.0,
                getMultiplierAsDouble(player, statName)
        );

        if (!Double.isFinite(amount) || amount >= Integer.MAX_VALUE) {
            throw new IllegalStateException(NewYearI18n.STAT_NEW_YEAR_STAT_SERVICE_INVALID_HARVEST_BONUS);
        }

        int whole = (int) Math.floor(amount);

        return whole + (ThreadLocalRandom.current().nextDouble() < amount - whole ? 1 : 0);
    }
}
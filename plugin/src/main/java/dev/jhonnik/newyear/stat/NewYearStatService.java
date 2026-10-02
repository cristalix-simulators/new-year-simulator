package dev.jhonnik.newyear.stat;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public class NewYearStatService {

    public BigNumber getMultiplier(SimulatorPlayer player, String statName) {
        return player.getStatValue(statName).copy().add(1.0);
    }

    public double getMultiplierAsDouble(SimulatorPlayer player, String statName) {
        return getMultiplier(player, statName).toDouble();
    }

    public BigNumber applyBonus(SimulatorPlayer player, BigNumber baseAmount, String statName) {
        return baseAmount.copy().multiply(getMultiplier(player, statName));
    }
}

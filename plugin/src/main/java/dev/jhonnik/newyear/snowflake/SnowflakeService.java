package dev.jhonnik.newyear.snowflake;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.snowflake.config.SnowflakeRange;
import dev.jhonnik.newyear.snowflake.config.SnowflakesConfig;
import dev.jhonnik.newyear.snowflake.config.TreeSnowflakeRate;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.CursorMessage;

import java.util.concurrent.ThreadLocalRandom;

public class SnowflakeService {

    private final ConfigSupplier<SnowflakesConfig> snowflakesConfig;
    private final NewYearStatService newYearStatService;

    public SnowflakeService(ConfigSupplier<SnowflakesConfig> snowflakesConfig, NewYearStatService newYearStatService) {
        this.snowflakesConfig = snowflakesConfig;
        this.newYearStatService = newYearStatService;
    }

    public BigNumber giveForFlower(NewYearPlayer player, Flower flower, double toolMultiplier) {
        SnowflakeRange range = snowflakesConfig.get().requireFlowerRange(flower.getLevel(), flower.getRarity());

        long min = range.getMin().toLong();
        long max = range.getMax().toLong();

        long baseAmount;
        if (min == max) {
            baseAmount = min;
        } else {
            baseAmount = ThreadLocalRandom.current().nextLong(min, max + 1);
        }

        BigNumber amount = applyMultipliers(player, new BigNumber(baseAmount), toolMultiplier);

        return give(player, amount);
    }

    public BigNumber giveForTree(
            NewYearPlayer player,
            int treeLevel,
            BigNumber collectedWood,
            double toolMultiplier
    ) {
        TreeSnowflakeRate rate = snowflakesConfig.get().requireTreeRate(treeLevel);

        BigNumber baseAmount = collectedWood.divide(rate.getWoodRequired()).floor()
                .multiply(rate.getSnowflakesPerReward());
        BigNumber amount = applyMultipliers(player, baseAmount, toolMultiplier);

        return give(player, amount);
    }

    public BigNumber giveForSnow(NewYearPlayer player, BigNumber baseAmount) {
        return give(player, applyMultipliers(player, baseAmount, 1.0));
    }

    private BigNumber applyMultipliers(NewYearPlayer player, BigNumber baseAmount, double toolMultiplier) {
        BigNumber amount = baseAmount.multiply(Math.max(0.0, toolMultiplier));

        return newYearStatService.applyBonus(player, amount, NewYearStat.SNOWFLAKE_BONUS);
    }

    private BigNumber give(NewYearPlayer player, BigNumber amount) {
        if (!amount.greaterThan(BigNumber.ZERO)) {
            return BigNumber.ZERO;
        }

        String resourceName =
                snowflakesConfig.get().getResourceName();

        player.addResource(resourceName, amount);

        var bukkitPlayer = player.getPlayer();
        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            CursorMessage message = CursorMessage.builder()
                    .messages("§b+" + amount.getFormatted() + " \uE3C5")
                    .build();
            Wada.get().getAlertManager().sendCursorMessage(message, bukkitPlayer);
        }

        return amount;
    }
}

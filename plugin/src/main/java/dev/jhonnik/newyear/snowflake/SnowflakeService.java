package dev.jhonnik.newyear.snowflake;

import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.snowflake.config.SnowflakeRange;
import dev.jhonnik.newyear.snowflake.config.SnowflakesConfig;
import dev.jhonnik.newyear.snowflake.config.TreeSnowflakeRate;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;

import java.util.concurrent.ThreadLocalRandom;

public class SnowflakeService {

    private final ConfigSupplier<SnowflakesConfig> snowflakesConfig;

    public SnowflakeService(ConfigSupplier<SnowflakesConfig> snowflakesConfig) {
        this.snowflakesConfig = snowflakesConfig;
    }

    public BigNumber giveForFlower(NewYearPlayer player, Flower flower, double multiplier) {
        SnowflakeRange range = snowflakesConfig.get().requireFlowerRange(flower.getLevel(), flower.getRarity());

        long min = range.getMin().toLong();
        long max = range.getMax().toLong();

        long baseAmount;
        if (min == max) {
            baseAmount = min;
        } else {
            baseAmount = ThreadLocalRandom.current().nextLong(min, max + 1);
        }

        BigNumber amount = applyMultiplier(new BigNumber(baseAmount), multiplier);

        return give(player, amount, false);
    }

    public BigNumber giveForTree(NewYearPlayer player, int treeLevel, BigNumber collectedWood, double multiplier) {
        TreeSnowflakeRate rate = snowflakesConfig.get().requireTreeRate(treeLevel);

        BigNumber baseAmount = collectedWood.copy().divide(rate.getWoodRequired()).floor();
        BigNumber amount = applyMultiplier(baseAmount, multiplier);

        return give(player, amount, true);
    }

    private BigNumber applyMultiplier(BigNumber amount, double multiplier) {
        return amount.multiply(Math.max(0.0, multiplier));
    }

    private BigNumber give(NewYearPlayer player, BigNumber amount, boolean notify) {
        if (!amount.greaterThan(BigNumber.ZERO)) {
            return BigNumber.ZERO.copy();
        }

        String resourceName =
                snowflakesConfig.get().getResourceName();

        player.addResource(resourceName, amount);

        if (notify) {
            NotificationService.send(
                    player,
                    "§bВы получили снежинки: §f\uE3C5 %s",
                    amount.getFormatted()
            );
        }

        return amount;
    }
}

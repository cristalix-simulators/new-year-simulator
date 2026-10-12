package dev.jhonnik.newyear.gift.delivery.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class GiftOrderDefinition {

    private boolean enabled = true;

    @Min(1)
    private int minIntervalSeconds = 45;

    @Min(1)
    private int maxIntervalSeconds = 90;

    @Min(1)
    private int durationSeconds = 60;

    @DecimalMin("0.0")
    private double minBonus = 0.50;

    @DecimalMin("0.0")
    private double maxBonus = 1.50;

    @AssertTrue(message = "Invalid order interval")
    public boolean isIntervalValid() {
        return minIntervalSeconds <= maxIntervalSeconds;
    }

    @AssertTrue(message = "Invalid order bonus range")
    public boolean isBonusValid() {
        return Double.isFinite(minBonus) && Double.isFinite(maxBonus) && minBonus <= maxBonus;
    }
}

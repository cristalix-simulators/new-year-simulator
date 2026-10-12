package dev.jhonnik.newyear.gift.delivery.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class GiftThrowDefinition {

    @Min(1)
    private int chargeTicks = 16;

    @DecimalMin("0.01")
    private double minSpeed = 0.35;

    @DecimalMin("0.01")
    private double maxSpeed = 1.05;

    @DecimalMin("0.001")
    private double gravity = 0.035;

    @Min(1)
    private int maxFlightTicks = 60;

    @DecimalMin("0.01")
    private double hitRadius = 0.65;

    @DecimalMin("0.01")
    private double perfectRadius = 0.22;

    @DecimalMin("0.0")
    private double comboBonusPerHit = 0.05;

    @Min(1)
    private int maxCombo = 5;

    @AssertTrue(message = "Throw speeds must be finite and minSpeed <= maxSpeed")
    public boolean isSpeedRangeValid() {
        return Double.isFinite(minSpeed) && Double.isFinite(maxSpeed) && minSpeed <= maxSpeed;
    }

    @AssertTrue(message = "Perfect radius must be smaller than hit radius")
    public boolean isRadiusRangeValid() {
        return Double.isFinite(hitRadius) && Double.isFinite(perfectRadius) && perfectRadius < hitRadius;
    }
}

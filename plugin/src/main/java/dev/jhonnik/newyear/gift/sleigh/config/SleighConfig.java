package dev.jhonnik.newyear.gift.sleigh.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SleighConfig {

    private boolean enabled = true;

    @Min(1)
    private int maximumOrders = 3;

    @Min(1)
    private int minimumOrderSeconds = 300;

    @Min(1)
    private int maximumOrderSeconds = 600;

    @DecimalMin("0.0")
    private double orderBonus = 0.30;

    @NotBlank
    private String fastOrdersPerkId = "fast-order-refresh";

    @DecimalMin("1.0")
    private double fastOrdersMultiplier = 2;

    @DecimalMin("1.0")
    private double fuelCapacity = 100;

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
    @Max(500)
    private long timingToleranceMillis = 200;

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
    private boolean requireNearStation = true;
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
}

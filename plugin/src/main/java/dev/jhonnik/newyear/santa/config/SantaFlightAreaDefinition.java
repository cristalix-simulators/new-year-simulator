package dev.jhonnik.newyear.santa.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SantaFlightAreaDefinition {

    @NotBlank
    private String firstCornerPoint;

    @NotBlank
    private String secondCornerPoint;

    private int minGroundY = 0;

    private int maxGroundY = 150;

    @DecimalMin("1.0")
    private double minHeightAboveGround = 12;

    @DecimalMin("1.0")
    private double maxHeightAboveGround = 18;

    @AssertTrue(message = "Ground height range must be ordered")
    public boolean isGroundRangeValid() {
        return maxGroundY >= minGroundY;
    }

    @AssertTrue(message = "Flight height range must be finite and ordered")
    public boolean isFlightHeightRangeValid() {
        return Double.isFinite(minHeightAboveGround)
                && Double.isFinite(maxHeightAboveGround)
                && maxHeightAboveGround >= minHeightAboveGround;
    }
}

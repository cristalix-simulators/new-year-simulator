package dev.jhonnik.newyear.gift.delivery.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * The chimney the first gift of the guide is delivered to.
 */
@Data
public class GuideDeliveryTarget {

    @NotBlank
    private String worldId;

    @NotBlank
    private String chimneyId;

    public boolean matches(String worldId, String chimneyId) {
        return this.worldId.equals(worldId) && this.chimneyId.equals(chimneyId);
    }
}

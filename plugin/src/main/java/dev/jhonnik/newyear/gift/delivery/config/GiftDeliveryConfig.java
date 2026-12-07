package dev.jhonnik.newyear.gift.delivery.config;

import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class GiftDeliveryConfig {

    @Valid @NotNull
    private SleighConfig sleigh = new SleighConfig();

    @NotEmpty
    private List<@NotNull @Valid ChimneyDefinition> chimneys;

    @Valid @NotNull
    private GuideDeliveryTarget guideTarget;

    /**
     * Checked with the rest of the config, so a reload with a missing guide chimney is rejected before it goes live.
     */
    @AssertTrue(message = "The guide delivery target is not one of the chimneys")
    public boolean isGuideTargetConfigured() {
        if (guideTarget == null || chimneys == null) {
            return true;
        }
        return chimneys.stream()
                .anyMatch(chimney -> chimney != null && guideTarget.matches(chimney.getWorldId(), chimney.getId()));
    }
}

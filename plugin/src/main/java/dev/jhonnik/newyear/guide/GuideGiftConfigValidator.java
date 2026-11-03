package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;

public final class GuideGiftConfigValidator {

    private GuideGiftConfigValidator() {
    }

    public static void validate(GuideConfig guideConfig, GiftDeliveryConfig deliveryConfig) {
        for (GuideStage stage : guideConfig.getStages()) {
            for (GuideRequirement entry : stage.getRequirements()) {
                if (!(entry.getRequirement() instanceof DeliverGuideGiftRequirement requirement)) {
                    continue;
                }

                boolean targetExists = deliveryConfig.getChimneys()
                        .stream()
                        .anyMatch(chimney ->
                                requirement.getWorldId().equals(chimney.getWorldId())
                                        && requirement.getChimneyId().equals(chimney.getId()));

                if (!targetExists) {
                    throw new IllegalStateException(
                            "Guide delivery target is not configured."
                                    + " requirementId=" + requirement.getId()
                                    + ", worldId=" + requirement.getWorldId()
                                    + ", chimneyId=" + requirement.getChimneyId()
                    );
                }
            }
        }
    }
}
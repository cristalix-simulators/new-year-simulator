package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.guide.GuideStageHandler;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public final class GuideGiftStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final GuideGiftService guideGiftService;

    public GuideGiftStageHandler(GuideGiftService guideGiftService) {
        this.guideGiftService = guideGiftService;
    }

    @Override
    public void onRequirementStarted(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        if (simulatorPlayer instanceof NewYearPlayer player && requirement.getRequirement() instanceof DeliverGuideGiftRequirement) {
            guideGiftService.prepare(player);
        }
    }

    @Override
    public void onStageUpdated(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        if (simulatorPlayer instanceof NewYearPlayer player) {
            guideGiftService.prepare(player);
        }
    }
}
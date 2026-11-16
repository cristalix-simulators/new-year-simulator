package dev.jhonnik.newyear.guide;

import dev.jhonnik.newyear.player.NewYearPlayer;

public final class FirstGiftGuide {

    private FirstGiftGuide() {
    }

    public static boolean isStage(NewYearPlayer player, String stageId) {
        var state = player.getGuideState();
        return !state.isSkipped() && !state.isCompleted()
                && !state.isStageCompleted(stageId) && stageId.equals(state.getCurrentStageId());
    }
}

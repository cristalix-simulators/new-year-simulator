package dev.jhonnik.newyear.event.race;

import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

/**
 * Takes the position that the client of a racer reports.
 */
public final class RaceReportListener implements PayloadListener<RacePayload.Report> {

    private final SleighRaceService raceService;

    public RaceReportListener(SleighRaceService raceService) {
        this.raceService = raceService;
    }

    @Override
    public @NonNull String getChannel() {
        return RacePayload.REPORT;
    }

    @Override
    public void onMessage(@NonNull Player player, RacePayload.Report payload) {
        if (raceService.isParticipant(player)) {
            raceService.onReport(player, payload);
        }
    }

}

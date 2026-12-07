package dev.jhonnik.newyear.gift.sleigh.listener;

import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.util.ModuleScheduler;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;
import org.bukkit.entity.Player;

/**
 * Turning the hiding of players off shows every player again, the flying ones included. They are hidden once more
 * on the next tick, after the core visibility handler is done (the order of the handlers is not defined).
 */
public final class SleighVisibilitySettingsHandler
        implements UpdateSettingsHandler<NewYearPlayer, SimulatorPlayerSettings> {

    private final SleighService service;
    private final ModuleScheduler scheduler;

    public SleighVisibilitySettingsHandler(SleighService service, ModuleScheduler scheduler) {
        this.service = service;
        this.scheduler = scheduler;
    }

    @Override
    public boolean shouldUpdate(NewYearPlayer player, SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isHidePlayers() && !currentSettings.isHidePlayers();
    }

    @Override
    public void onUpdate(NewYearPlayer player, SimulatorPlayerSettings settings) {
        scheduler.run(() -> {
            Player viewer = player.getPlayer();
            if (viewer != null && viewer.isOnline()) {
                service.hideFlyingPlayersFrom(viewer);
            }
        });
    }
}

package dev.jhonnik.newyear.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

public class NewYearPlayerService extends SimulatorPlayerService<NewYearPlayer> {

    public NewYearPlayerService(DonateService donateService, ConfigSupplier<PlayerConfig> playerConfig) {
        super(donateService, playerConfig);
    }
}

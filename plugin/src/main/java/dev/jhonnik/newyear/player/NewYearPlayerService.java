package dev.jhonnik.newyear.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

public class NewYearPlayerService extends SimulatorPlayerService<NewYearPlayer> {

    public NewYearPlayerService(DonateService donateService, ConfigSupplier<PlayerConfig> playerConfig) {
        super(donateService, playerConfig);
    }

    @Override
    public boolean addItem(NewYearPlayer player, GameObject item) {
        if (item instanceof GameResource resource && ("money".equals(resource.getName()) || "snowflakes".equals(resource.getName()))) {
            player.addResource(resource);
            return true;
        }

        return super.addItem(player, item);
    }
}

package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.NewYearResource;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

public class NewYearPlayerService extends SimulatorPlayerService<NewYearPlayer> {

    private final Map<String, BiConsumer<NewYearPlayer, GameResource>> resourceReceivers = new HashMap<>();

    public NewYearPlayerService(DonateService donateService, ConfigSupplier<PlayerConfig> playerConfig) {
        super(donateService, playerConfig);
    }

    /**
     * The receiver takes over what happens when a player gets the resource.
     */
    public void registerResourceReceiver(String name, BiConsumer<NewYearPlayer, GameResource> receiver) {
        resourceReceivers.put(name, receiver);
    }

    @Override
    public boolean addItem(NewYearPlayer player, GameObject item) {
        if (item instanceof GameResource resource) {
            BiConsumer<NewYearPlayer, GameResource> receiver = resourceReceivers.get(resource.getName());
            if (receiver != null) {
                receiver.accept(player, resource);
                return true;
            }
            if (NewYearResource.MONEY.equals(resource.getName()) || NewYearResource.SNOWFLAKES.equals(resource.getName())) {
                player.addResource(resource);
                return true;
            }
        }

        return super.addItem(player, item);
    }
}

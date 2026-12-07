package dev.jhonnik.newyear.eventchest;

import dev.jhonnik.newyear.eventchest.config.EventChestConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;

/**
 * Puts the key shards of the event chest together.
 */
@Slf4j
public final class EventChestService {

    private final ConfigSupplier<EventChestConfig> config;
    private final NewYearPlayerService playerService;

    public EventChestService(ConfigSupplier<EventChestConfig> config, NewYearPlayerService playerService) {
        this.config = config;
        this.playerService = playerService;
    }

    public void register() {
        playerService.registerResourceReceiver(config.get().getShardResource(), this::receiveShards);
    }

    private void receiveShards(NewYearPlayer player, GameResource received) {
        EventChestConfig current = config.get();
        GameResource shards = player.addResource(received);
        long keys = shards.getValue().toLong() / current.getShardsPerKey();
        if (keys == 0) {
            return;
        }

        player.subtractResource(current.getShardResource(), new BigNumber(keys * current.getShardsPerKey()));
        player.addResource(current.getKeyResource(), new BigNumber(keys));
        NotificationService.send(player, NewYearI18n.EVENT_CHEST_KEY_ASSEMBLED);
        log.info("Event chest keys assembled. playerId={}, keys={}", player.getId(), keys);
    }

}

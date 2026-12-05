package dev.jhonnik.newyear.event.arena;

import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.world.WorldLoader;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

/**
 * What every arena of the realm works with.
 *
 * @param worldLoader one for all arenas: every loader adds its own global packet handler
 */
public record ArenaServices(EventPlugin plugin,
                            ObjectMapper objectMapper,
                            WorldLoader worldLoader,
                            ISocketClient socketClient,
                            ITransferService transferService) {
}

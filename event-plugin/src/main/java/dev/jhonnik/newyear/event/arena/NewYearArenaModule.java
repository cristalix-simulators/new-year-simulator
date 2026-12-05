package dev.jhonnik.newyear.event.arena;

import dev.jhonnik.newyear.event.arena.config.NewYearArenaConfigModule;
import dev.matswuuu.config.wada.world.LocationProvider;
import dev.matswuuu.simulator.AbstractModule;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.config.AbstractWorldDefinition;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.world.BaseWorld;
import gg.cristalix.wada.Wada;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Wires the game of one arena: its map, services, listeners and tasks. It is destroyed with the arena.
 */
public abstract class NewYearArenaModule<T extends NewYearArenaConfigModule> extends AbstractModule<T> {

    protected final NewYearArena<?> arena;
    protected final ArenaServices services;
    private final List<BaseWorld> maps = new ArrayList<>();

    protected NewYearArenaModule(NewYearArena<?> arena, ArenaServices services, T configModule) {
        super(arena.getPlugin(), services.objectMapper(), configModule);
        this.arena = arena;
        this.services = services;
    }

    public abstract ArenaGame getGame();

    /**
     * The map is loaded by now, so the Wada settings of the game can be placed on it.
     */
    @Override
    public void postInit() {
        LocationProvider locations = properties -> SimulatorWorldService.requireLocation(maps, properties.getLocation());
        configModule.getWadaConfigModule().init(locations, Wada.get());
        if (WadaAddons.get() != null) {
            configModule.getWadaAddonsConfigModule().init(WadaAddons.get());
        }
    }

    /**
     * Loads a map for this arena.
     */
    protected final BaseWorld loadMap(AbstractWorldDefinition definition) {
        AtomicReference<BaseWorld> loaded = new AtomicReference<>();
        services.worldLoader().loadWorlds(List.of(definition), (index, map, ignored) -> {
            arena.addWorld(map.getWorld());
            maps.add(map);
            loaded.set(map);
        });
        return loaded.get();
    }

}

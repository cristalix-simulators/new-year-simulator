package dev.jhonnik.newyear.event.arena.config;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.wada.WadaAddons;

import java.nio.file.Path;
import java.util.function.Predicate;

/**
 * The configs of one arena game. They are registered in the config module of the realm, which reads the files.
 */
public abstract class NewYearArenaConfigModule extends BaseConfigModule {

    /**
     * The id of the event: the type of its arenas and the {@code eventId} of its arena abuse.
     */
    public abstract String getEventId();

    /**
     * The name of the game in its config: {@code newYear.<path>}.
     */
    public abstract String getPath();

    /**
     * Registers the Wada settings of the game, {@code newYear.<path>.wada}. A subclass adds its own configs.
     */
    @Override
    public void registerConfigs(ConfigurationService service) {
        String path = "newYear.%s".formatted(getPath());
        wadaConfigModule.register(path, service);
        if (WadaAddons.get() != null) {
            wadaAddonsConfigModule.register(path, service);
        }
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return path -> true;
    }

    @Override
    public void init() {
    }

}

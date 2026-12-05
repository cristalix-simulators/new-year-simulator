package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaMetadata;
import ru.cristalix.core.multiarena.ArenaData;

public class SnowSumoArena extends NewYearArena<NewYearArenaMetadata> {

    private final SnowSumoConfigModule configModule;

    public SnowSumoArena(ArenaServices services, ArenaData data, SnowSumoConfigModule configModule) {
        super(services, data);
        this.configModule = configModule;
    }

    @Override
    public void init() {
        run(registerModule(new SnowSumoModule(this, services, configModule)).getGame());
    }

}

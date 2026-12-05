package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaMetadata;
import ru.cristalix.core.multiarena.ArenaData;

public class FrostHydraArena extends NewYearArena<NewYearArenaMetadata> {

    private final FrostHydraConfigModule configModule;

    public FrostHydraArena(ArenaServices services, ArenaData data, FrostHydraConfigModule configModule) {
        super(services, data);
        this.configModule = configModule;
    }

    @Override
    public void init() {
        run(registerModule(new FrostHydraModule(this, services, configModule)).getGame());
    }

}

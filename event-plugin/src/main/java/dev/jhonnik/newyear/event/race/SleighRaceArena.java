package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaMetadata;
import ru.cristalix.core.multiarena.ArenaData;

public class SleighRaceArena extends NewYearArena<NewYearArenaMetadata> {

    private final SleighRaceConfigModule configModule;

    public SleighRaceArena(ArenaServices services, ArenaData data, SleighRaceConfigModule configModule) {
        super(services, data);
        this.configModule = configModule;
    }

    @Override
    public void init() {
        run(registerModule(new SleighRaceModule(this, services, configModule)).getGame());
    }

}

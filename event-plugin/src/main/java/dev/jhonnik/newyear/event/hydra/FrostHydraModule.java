package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaModule;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import ru.cristalix.core.event.EventContext;

public class FrostHydraModule extends NewYearArenaModule<FrostHydraConfigModule> {

    private FrostHydraService hydraService;

    public FrostHydraModule(NewYearArena<?> arena, ArenaServices services, FrostHydraConfigModule configModule) {
        super(arena, services, configModule);
    }

    @Override
    public ArenaGame getGame() {
        return hydraService;
    }

    @Override
    public void preInit() {
        FrostHydraConfig config = configModule.getFrostHydraConfig().get();
        FrostHydraMap map = new FrostHydraMap(loadMap(config.getWorld()), config);
        this.hydraService = new FrostHydraService(arena, map, configModule.getFrostHydraConfig());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new FrostHydraListener(hydraService));
        context.every(1L, task -> hydraService.tick());
    }

    @Override
    public void destroy() {
        super.destroy();
        if (hydraService != null) {
            hydraService.shutdown();
        }
    }

}

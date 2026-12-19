package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaModule;
import dev.jhonnik.newyear.event.sumo.config.SnowSumoConfig;
import ru.cristalix.core.event.EventContext;

public class SnowSumoModule extends NewYearArenaModule<SnowSumoConfigModule> {

    private SnowSumoService sumoService;

    public SnowSumoModule(NewYearArena<?> arena, ArenaServices services, SnowSumoConfigModule configModule) {
        super(arena, services, configModule);
    }

    @Override
    public ArenaGame getGame() {
        return sumoService;
    }

    @Override
    public void preInit() {
        SnowSumoConfig config = configModule.getSnowSumoConfig().get();
        SnowSumoMap map = new SnowSumoMap(loadMap(config.getWorld()), config);
        this.sumoService = new SnowSumoService(arena, map, configModule.getSnowSumoConfig());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new SnowSumoListener(sumoService));
        context.every(20L, task -> sumoService.tick());
        context.every(5L, task -> sumoService.checkFallen());
        context.every(2L, task -> {
            sumoService.holdInside();
            sumoService.spinBonuses();
        });
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();
        arena.getMessageService().registerListener(new SnowSumoDashListener(sumoService));
    }

}

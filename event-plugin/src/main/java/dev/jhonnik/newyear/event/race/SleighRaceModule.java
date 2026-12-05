package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaServices;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.arena.NewYearArenaModule;
import dev.jhonnik.newyear.event.race.config.RaceConfig;
import dev.matswuuu.simulator.settings.PlayerVisibilityService;
import ru.cristalix.core.event.EventContext;
import ru.cristalix.core.spectate.ISpectateService;

public class SleighRaceModule extends NewYearArenaModule<SleighRaceConfigModule> {

    private PlayerVisibilityService visibilityService;
    private SleighRaceService raceService;

    public SleighRaceModule(NewYearArena<?> arena, ArenaServices services, SleighRaceConfigModule configModule) {
        super(arena, services, configModule);
    }

    @Override
    public ArenaGame getGame() {
        return raceService;
    }

    @Override
    public void preInit() {
        RaceConfig config = configModule.getRaceConfig().get();
        SleighRaceMap map = new SleighRaceMap(loadMap(config.getWorld()), config);
        this.visibilityService = new PlayerVisibilityService(plugin, ISpectateService.get());
        this.raceService = new SleighRaceService(arena, map, configModule.getRaceConfig(),
                configModule.getDeliveryConfig(), visibilityService);
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new RaceListener(raceService));
        context.every(SleighRaceService.TICK_PERIOD_TICKS, task -> raceService.tick());
        context.every(SleighRaceService.STATE_PERIOD_TICKS, task -> raceService.broadcastState());
        context.every(SleighRaceService.POSITIONS_PERIOD_TICKS, task -> raceService.broadcastPositions());
        context.every(PlayerVisibilityService.TAB_SYNC_INTERVAL_TICKS, task -> visibilityService.syncListNames());
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();
        arena.getMessageService().registerListener(new RaceReportListener(raceService));
    }

}

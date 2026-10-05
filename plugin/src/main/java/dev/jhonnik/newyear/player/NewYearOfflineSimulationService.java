package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerSimulationContext;

public class NewYearOfflineSimulationService {

    private final ElfSimulationService elves;
    private final RecyclerService recyclers;

    public NewYearOfflineSimulationService(ElfSimulationService elves, RecyclerService recyclers) {
        this.elves = elves;
        this.recyclers = recyclers;
    }

    public void initialize(NewYearPlayer player) {
        long now = System.currentTimeMillis();

        player.setPendingElfOfflineReport(null);
        player.setPendingRecyclerOfflineReport(null);

        RecyclerSimulationContext context = recyclers.beginOfflineSimulation(player, now);

        elves.initializeOffline(player, now, context);
        recyclers.finishOfflineSimulation(player, context);
    }

    public void destroy(NewYearPlayer player) {
        long now = System.currentTimeMillis();

        elves.process(player, now);
        recyclers.processUntil(player, now);
    }
}

package dev.jhonnik.newyear.rebirth;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.elf.ElfVisualService;
import dev.jhonnik.newyear.elf.ElfWorkforceState;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSession;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rebirth.RebornHandler;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;

import java.util.ArrayList;
import java.util.List;

public class NewYearRebornHandler extends RebornHandler<NewYearPlayer> {

    private static final List<String> RESET_RESOURCES = List.of(NewYearResource.MONEY, NewYearResource.SNOWFLAKES);

    private final NewYearPlayerService playerService;
    private final ToolService toolService;
    private final FlowerService flowerService;
    private final ElfSimulationService elfSimulationService;
    private final ElfVisualService elfVisualService;
    private final RecyclerService recyclerService;
    private final SleighService sleighService;
    private final NewYearPlayerSession session;

    public NewYearRebornHandler(
            ConfigSupplier<RebirthConfig> rebirthConfig,
            NewYearPlayerService playerService,
            ToolService toolService,
            FlowerService flowerService,
            ElfSimulationService elfSimulationService,
            ElfVisualService elfVisualService,
            RecyclerService recyclerService,
            SleighService sleighService,
            NewYearPlayerSession session
    ) {
        super(rebirthConfig);

        this.playerService = playerService;
        this.toolService = toolService;
        this.flowerService = flowerService;
        this.elfSimulationService = elfSimulationService;
        this.elfVisualService = elfVisualService;
        this.recyclerService = recyclerService;
        this.sleighService = sleighService;
        this.session = session;
    }

    @Override
    public void onReborn(NewYearPlayer player, RebirthLevelProperties level) {
        session.stopActions(player);
        clearProduction(player);
        restoreInitialState(player);

        super.onReborn(player, level);

        player.invalidateStatCache();
    }

    private void clearProduction(NewYearPlayer player) {
        // Only the currencies of the production loop start over; keys, crystals and fragments are kept.
        for (String name : RESET_RESOURCES) {
            player.subtractResource(name, player.requireResource(name).getValue());
        }

        for (GameObject item : new ArrayList<>(player.getInventory().getItems().values())) {
            if (item instanceof NewYearResourceObject
                    || item instanceof Toy
                    || item instanceof Gift) {
                playerService.takeItem(player, item);
            }
        }

        recyclerService.resetForRebirth(player);
        sleighService.resetForRebirth(player);
        player.getWrappingPaperCrafts().clear();
        player.getToyMachineCooldownEndsAt().clear();


        player.setElfWorkforce(new ElfWorkforceState());
        player.setPendingElfOfflineReport(null);
    }

    private void restoreInitialState(NewYearPlayer player) {
        toolService.resetForRebirth(player);
        elfSimulationService.initializeFresh(player);

        flowerService.resetForRebirth(player);
        elfVisualService.enable(player);
    }
}

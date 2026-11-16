package dev.jhonnik.newyear.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

public final class NewYearPetService extends PetService {

    public NewYearPetService(SimulatorPlayerService<?> playerService, ConfigSupplier<PetConfig> petConfig) {
        super(playerService, petConfig);
    }

    @Override
    public int getMaxActivePets(SimulatorPlayer player) {
        return super.getMaxActivePets(player)
                + (player instanceof NewYearPlayer newYearPlayer && newYearPlayer.isQuestPetSlotUnlocked() ? 1 : 0);
    }
}

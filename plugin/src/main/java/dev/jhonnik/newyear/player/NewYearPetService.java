package dev.jhonnik.newyear.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

public final class NewYearPetService extends PetService {

    public static final String QUEST_PET_SLOT_PERK = "pet-quest-slot";

    public NewYearPetService(SimulatorPlayerService<?> playerService, ConfigSupplier<PetConfig> petConfig) {
        super(playerService, petConfig);
    }

    @Override
    public int getMaxActivePets(SimulatorPlayer player) {
        // The flag is what a quest unlocked before the slot became a perk reward, so it still counts.
        boolean questSlot = player.hasPerk(QUEST_PET_SLOT_PERK)
                || (player instanceof NewYearPlayer newYearPlayer && newYearPlayer.isQuestPetSlotUnlocked());
        return super.getMaxActivePets(player) + (questSlot ? 1 : 0);
    }
}

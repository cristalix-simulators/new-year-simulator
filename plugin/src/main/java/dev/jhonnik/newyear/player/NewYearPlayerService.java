package dev.jhonnik.newyear.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

public class NewYearPlayerService extends SimulatorPlayerService<NewYearPlayer> {

    public NewYearPlayerService(DonateService donateService, ConfigSupplier<PlayerConfig> playerConfig) {
        super(donateService, playerConfig);
    }

    @Override
    public boolean addItem(NewYearPlayer player, GameObject item) {
        if (item instanceof Perk perk) {
            switch (perk.getName()) {
                case LootBoxConfig.X3_OPEN_ID ->
                        player.getPurchasedDonate().putIfAbsent(LootBoxConfig.X3_OPEN_ID, 1);
                case "patron-quest-slot" -> {
                    if (!player.getPatrons().isQuestSlotUnlocked()) {
                        player.getPatrons().setQuestSlotUnlocked(true);
                        player.getPatrons().setRevision(player.getPatrons().getRevision() + 1);
                    }
                }
                case "pet-quest-slot" -> player.setQuestPetSlotUnlocked(true);
                default -> { return super.addItem(player, item); }
            }
            player.getPerks().removeIf(existing -> existing.getName().equals(perk.getName()));
            player.getPerks().add(perk);
            player.invalidateStatCache();
            return true;
        }
        if (item instanceof GameResource resource && ("money".equals(resource.getName()) || "snowflakes".equals(resource.getName()))) {
            player.addResource(resource);
            return true;
        }

        return super.addItem(player, item);
    }
}

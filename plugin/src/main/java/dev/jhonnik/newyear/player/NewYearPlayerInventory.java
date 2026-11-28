package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.artifact.Artifact;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.inventory.donate.GiftInventoryDonateProcessor;
import dev.jhonnik.newyear.player.donate.InventoryExpansionDonateProcessor;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;

public class NewYearPlayerInventory extends SimulatorPlayerInventory {

    private final NewYearPlayer player;

    public NewYearPlayerInventory(NewYearPlayer player) {
        this.player = player;
    }

    @Override
    public String getSection(String itemType) {
        return Artifact.TYPE.equals(itemType) ? Artifact.SECTION : super.getSection(itemType);
    }

    @Override
    public void setItems(Multimap<String, GameObject> items) {
        Multimap<String, GameObject> migrated =
                ArrayListMultimap.create();
        items.entries().forEach(entry -> migrated.put(
                entry.getValue() instanceof NewYearResourceObject ? OTHER : entry.getKey(),
                entry.getValue()
        ));
        super.setItems(migrated);
    }

    @Override
    public String getSection(GameObject item) {
        if (item instanceof NewYearResourceObject) {
            return NewYearResourceObject.SECTION;
        }

        if (item instanceof Gift) {
            return Gift.SECTION;
        }

        if (item instanceof Toy) {
            return Toy.SECTION;
        }

        return super.getSection(item);
    }

    @Override
    public int getLimit(String itemType) {
        int baseLimit = super.getLimit(itemType);

        if ((Toy.TYPE.equals(itemType)
                || Pet.TYPE.equals(itemType)
                || Aura.TYPE.equals(itemType)
                || Artifact.TYPE.equals(itemType))
                && player.hasPerk(InventoryExpansionDonateProcessor.ID)) {
            return baseLimit + InventoryExpansionDonateProcessor.BONUS_SLOTS;
        }

        if (Gift.TYPE.equals(itemType)
                && player.hasPerk(GiftInventoryDonateProcessor.ID)) {
            return baseLimit * GiftInventoryDonateProcessor.SLOT_MULTIPLIER;
        }

        return baseLimit;
    }

    @Override
    public boolean isLimitReached(String section, GameObject item) {
        if (item instanceof NewYearResourceObject) {
            return false;
        }

        if (item instanceof GameResource) {
            return false;
        }

        return super.isLimitReached(section, item);
    }
}

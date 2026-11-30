package dev.jhonnik.newyear.toy.inventory;

import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.player.inventory.DeleteInventoryItemsListener;
import dev.jhonnik.newyear.toy.Toy;

public class DeleteToysListener extends DeleteInventoryItemsListener<Toy> {

    public DeleteToysListener(NewYearPlayerService playerService) {
        super(playerService, Toy.SECTION, Toy.class, Toy::getId, (player, toy) -> true);
    }

}

package dev.jhonnik.newyear.toy.inventory;

import com.mongodb.lang.NonNull;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;

public class RequestLoadToysListener implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    public RequestLoadToysListener(InventoryMenu inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NonNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!Toy.SECTION.equals(payload.getPageId())) {
            return;
        }

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        inventoryMenu.loadItems(
                simulatorPlayer,
                Toy.SECTION,
                -1,
                payload.getOffset(),
                payload.getSortSettings()
        );
    }
}

package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class RequestLoadResourcesListener implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    public RequestLoadResourcesListener(InventoryMenu inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!NewYearResourceObject.SECTION.equals(payload.getPageId())) {
            return;
        }
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        inventoryMenu.loadItems(
                simulatorPlayer,
                NewYearResourceObject.SECTION,
                -1,
                payload.getOffset(),
                payload.getSortSettings()
        );
    }
}

package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftStationDefinition;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenu;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GiftCraftButtonManager {

    private static final double INTERACTION_DISTANCE = 4.0;
    private static final double INTERACTION_DISTANCE_SQUARED = INTERACTION_DISTANCE * INTERACTION_DISTANCE;

    private final Map<UUID, GiftCraftButton> buttons = new HashMap<>();

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final GiftCraftMenu giftCraftMenu;

    public GiftCraftButtonManager(
            VisualObjectService visualObjectService,
            SimulatorWorldService worldService,
            GiftCraftMenu giftCraftMenu,
            ConfigSupplier<GiftCraftConfig> craftConfig

    ) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.giftCraftMenu = giftCraftMenu;
        init(craftConfig.get());
        craftConfig.onReload(this::clear, this::init);
    }

    public void click(NewYearPlayer player, UUID buttonId) {
        if (buttonId == null) {
            return;
        }

        GiftCraftButton button = buttons.get(buttonId);
        if (button == null) {
            return;
        }

        if (!isNear(player, button.getLocation())) {
            return;
        }

        button.click(player);
    }

    private void init(GiftCraftConfig config) {
        for (GiftCraftStationDefinition station : config.getStations()) {
            Location location = worldService.requireLocation(station.getPoint());

            GiftCraftButton button = new GiftCraftButton(location);

            button.setLocationAndRotation(location);
            button.setKey(station.getKey());
            button.setText(station.getText());
            button.setTexture(station.getTexture());
            button.setSize(station.getSize());

            button.setOnClick(player -> giftCraftMenu.open(player, station.getLevel()));

            visualObjectService.addVisualObjects(button);
            buttons.put(button.getId(), button);
        }
    }

    private void clear(GiftCraftConfig ignored) {
        visualObjectService.removeVisualObjects(buttons.values());
        buttons.clear();
    }

    private boolean isNear(NewYearPlayer player, Location stationLocation) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return false;
        }

        Location playerLocation = bukkitPlayer.getLocation();

        if (stationLocation.getWorld() == null || !stationLocation.getWorld().equals(playerLocation.getWorld())) {
            return false;
        }

        double x = playerLocation.getX() - stationLocation.getX();
        double y = playerLocation.getY() - stationLocation.getY();
        double z = playerLocation.getZ() - stationLocation.getZ();

        return x * x + y * y + z * z <= INTERACTION_DISTANCE_SQUARED;
    }
}

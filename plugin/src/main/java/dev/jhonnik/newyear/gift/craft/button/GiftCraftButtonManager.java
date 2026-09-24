package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftStationDefinition;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenu;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GiftCraftButtonManager {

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
}

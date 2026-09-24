package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.wrappingpaper.button.config.WrappingPaperCraftStationDefinition;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftConfig;
import dev.jhonnik.newyear.wrappingpaper.menu.WrappingPaperCraftMenu;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WrappingPaperCraftButtonManager {

    private final Map<UUID, WrappingPaperCraftButton> buttons = new HashMap<>();

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final WrappingPaperCraftMenu craftMenu;

    public WrappingPaperCraftButtonManager(
            VisualObjectService visualObjectService,
            SimulatorWorldService worldService,
            WrappingPaperCraftMenu craftMenu,
            ConfigSupplier<WrappingPaperCraftConfig> craftConfig
    ) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.craftMenu = craftMenu;

        init(craftConfig.get());
        craftConfig.onReload(this::clean, this::init);
    }

    private void init(WrappingPaperCraftConfig config) {
        for (WrappingPaperCraftStationDefinition station : config.getStations()) {
            Location location = worldService.requireLocation(station.getPoint());

            WrappingPaperCraftButton button =
                    new WrappingPaperCraftButton(location);

            button.setLocationAndRotation(location);
            button.setKey(station.getKey());
            button.setText(station.getText());
            button.setTexture(station.getTexture());
            button.setSize(station.getSize());

            button.setOnClick(player -> craftMenu.open(player, station.getLevel()));

            visualObjectService.addVisualObjects(button);
            buttons.put(button.getId(), button);
        }
    }

    private void clean(WrappingPaperCraftConfig ignored) {
        visualObjectService.removeVisualObjects(buttons.values());
        buttons.clear();
    }

    public Optional<WrappingPaperCraftButton> getButton(UUID buttonId) {
        return Optional.ofNullable(buttons.get(buttonId));
    }
}
package dev.jhonnik.newyear.flower.tool;

import dev.jhonnik.newyear.flower.tool.config.FlowerToolConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
public class FlowerToolService {

    private boolean zoneInfoLogged;

    private final Set<UUID> zonePlayers = new HashSet<>();

    private final ConfigSupplier<FlowerToolConfig> config;
    private final GameObjectService gameObjectService;

    public FlowerToolService(ConfigSupplier<FlowerToolConfig> config, GameObjectService gameObjectService) {
        this.config = config;
        this.gameObjectService = gameObjectService;
    }

    public void initialize(NewYearPlayer player) {
        gameObjectService.normalize(player.getFlowerTools().values());

        String defaultToolName = config.get().getDefaultTool();

        if (!player.hasFlowerTool(defaultToolName)) {
            FlowerTool defaultTool = gameObjectService.create(defaultToolName);
            player.addFlowerTool(defaultTool);
        }

        if (player.getSelectedFlowerTool().isEmpty()) {
            player.setSelectedFlowerToolName(defaultToolName);
        }
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                updatePlayerState(player);
            }
        }
    }

    public boolean isInFlowerZone(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        SimulatorWorld world = player.getCurrentWorld();

        if (bukkitPlayer == null || world == null) {
            return false;
        }

        String zoneName = config.get().getZone();
        Optional<WorldZone> zoneOptional = world.getMap().getZone(zoneName);

        if (zoneOptional.isEmpty()) {
            log.warn("Flower zone '{}' was not found", zoneName);
            return false;
        }

        WorldZone zone = zoneOptional.get();

        if (!zoneInfoLogged) {
            log.info(
                    "Loaded flower zone: name={}, type={}, min={}, max={}, center={}",
                    zoneName,
                    zone.getClass().getSimpleName(),
                    zone.getMinVector(),
                    zone.getMaxVector(),
                    zone.getCenterVector()
            );

            zoneInfoLogged = true;
        }

        return zone.contains(bukkitPlayer);
    }

    private void updatePlayerState(NewYearPlayer player) {
        UUID playerId = player.getId();
        boolean isInZone = isInFlowerZone(player);

        if (isInZone) {
            if (zonePlayers.add(playerId)) {
                giveTool(player);
            }

            return;
        }

        zonePlayers.remove(playerId);
        removeTool(player);
    }

    public void giveTool(NewYearPlayer player) {
        Optional<FlowerTool> toolOptional = player.getSelectedFlowerTool();

        if (toolOptional.isEmpty()) return;

        FlowerTool tool = toolOptional.get();
        ItemDisplay display = (ItemDisplay) tool.getDisplay();
        ItemStack itemStack = display.getItem();

        Player bukkitPlayer = player.getPlayer();

        for (int slot = 0; slot < 9; slot++) {
            bukkitPlayer.getInventory().setItem(slot, itemStack.clone());
        }
    }

    public void refreshTool(NewYearPlayer player) {
        if (isInFlowerZone(player)) {
            giveTool(player);
        }
    }

    private void removeTool(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();

        for (int slot = 0; slot < 9; slot ++) {
            bukkitPlayer.getInventory().clear(slot);
        }
    }

    public void destroy(NewYearPlayer player) {
        zonePlayers.remove(player.getId());

        if (player.getPlayer() != null) {
            removeTool(player);
        }
    }
}

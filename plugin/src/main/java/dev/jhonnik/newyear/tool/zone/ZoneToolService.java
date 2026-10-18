package dev.jhonnik.newyear.tool.zone;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.function.Consumer;

@Slf4j
public class ZoneToolService {

    private final List<ZoneToolBinding> bindings = new ArrayList<>();
    private final Map<UUID, String> activeCategories = new HashMap<>();
    private final List<Consumer<NewYearPlayer>> toolChangeListeners = new ArrayList<>();

    public void register(ConfigSupplier<? extends ZoneToolConfig> config) {
        bindings.add(new ZoneToolBinding(config));
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                updatePlayerState(player);
            }
        }
    }

    public void addToolChangeListener(Consumer<NewYearPlayer> listener) {
        toolChangeListeners.add(listener);
    }

    private void notifyToolChanged(NewYearPlayer player) {
        toolChangeListeners.forEach(listener -> listener.accept(player));
    }

    private void updatePlayerState(NewYearPlayer player) {
        ZoneToolBinding binding = findCurrentBinding(player).orElse(null);
        String previousCategory = activeCategories.get(player.getId());

        if (binding == null) {
            if (previousCategory != null) {
                activeCategories.remove(player.getId());
                clearHotbar(player);
                notifyToolChanged(player);
            }

            return;
        }

        String currentCategory = binding.getToolCategory();

        if (!currentCategory.equals(previousCategory)) {
            activeCategories.put(player.getId(), currentCategory);
            giveSelectedTool(player, currentCategory);
            notifyToolChanged(player);
        }
    }

    private Optional<ZoneToolBinding> findCurrentBinding(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        SimulatorWorld simulatorWorld = player.getCurrentWorld();

        if (bukkitPlayer == null || simulatorWorld == null) return Optional.empty();

        for (ZoneToolBinding binding : bindings) {
            Optional<WorldZone> zone = simulatorWorld.getMap().getZone(binding.getZone());

            if (zone.isPresent() && zone.get().contains(bukkitPlayer)) {
                return Optional.of(binding);
            }
        }

        return Optional.empty();
    }

    private void giveSelectedTool(NewYearPlayer player, String category) {
        Tool tool = player.getSelectedTool(category).orElse(null);
        if (tool == null) {
            clearHotbar(player);
            return;
        }

        if (!(tool.getDisplay() instanceof ItemDisplay display)) {
            clearHotbar(player);
            return;
        }

        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null) return;

        ItemStack itemStack = display.getItem();

        for (int slot = 0; slot < 9; slot++) {
            bukkitPlayer.getInventory().setItem(slot, itemStack.clone());
        }
    }

    public void refreshTool(NewYearPlayer player) {
        String category = activeCategories.get(player.getId());

        if (category != null) {
            giveSelectedTool(player, category);
            notifyToolChanged(player);
        }
    }

    public Optional<Tool> getActiveTool(NewYearPlayer player, String requiredCategory) {
        String activeCategory = activeCategories.get(player.getId());
        if (!requiredCategory.equals(activeCategory)) {
            return Optional.empty();
        }

        return player.getSelectedTool(requiredCategory);
    }

    public boolean isInCategory(NewYearPlayer player, String category) {
        return category.equals(activeCategories.get(player.getId()));
    }

    public boolean isInToolZone(NewYearPlayer player) {
        return findCurrentBinding(player).isPresent();
    }

    private void clearHotbar(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null) return;

        for (int slot = 0; slot < 9; slot++) {
            bukkitPlayer.getInventory().clear(slot);
        }
    }

    public void destroy(NewYearPlayer player) {
        activeCategories.remove(player.getId());
        clearHotbar(player);
    }
}

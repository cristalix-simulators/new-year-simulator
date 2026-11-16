package dev.jhonnik.newyear.daynight;

import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.component.vignette.data.Vignette;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class NightVignetteService {

    private final Map<UUID, DayNightPhase> phases = new HashMap<>();

    public void update(Player player, DayNightPhase phase) {
        DayNightPhase previous = phases.put(player.getUniqueId(), phase);
        if (previous != null && previous != phase) {
            show(player, phase);
        }
    }

    public static void show(Player player, DayNightPhase phase) {
        Color color = phase == DayNightPhase.DAY
                ? new Color(1.0, 0.8, 0.25, 1.0)
                : new Color(0.25, 0.4, 1.0, 1.0);
        Wada.get().getVignetteHighlighter().show(Vignette.builder()
                .color(color)
                .build(), player);
    }

    public void removeOfflinePlayers() {
        phases.keySet().removeIf(playerId -> Bukkit.getPlayer(playerId) == null);
    }

    public void forget(Player player) {
        phases.remove(player.getUniqueId());
    }

    public void destroy() {
        phases.clear();
    }
}

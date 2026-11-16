package dev.jhonnik.newyear.weather;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FallingSnowService implements UpdateSettingsHandler<NewYearPlayer, SimulatorPlayerSettings> {

    private final Set<UUID> disabled = new HashSet<>();

    @Override
    public boolean shouldUpdate(NewYearPlayer player, SimulatorPlayerSettings oldSettings, SimulatorPlayerSettings currentSettings) {
        return true;
    }

    @Override
    public void onUpdate(NewYearPlayer player, SimulatorPlayerSettings settings) {
        NewYearPlayerSettings snowSettings = settings instanceof NewYearPlayerSettings next && next.hasFallingSnow()
                ? next : (NewYearPlayerSettings) player.getSettings();
        update(player, snowSettings.isFallingSnow());
    }

    public void update(NewYearPlayer player, boolean enabled) {
        if (enabled) {
            disabled.remove(player.getId());
        } else {
            disabled.add(player.getId());
        }
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null || !Boolean.TRUE.equals(player.getModStates().get("wada"))
                    || disabled.contains(player.getId())
                    || !(player.getSettings() instanceof NewYearPlayerSettings settings)
                    || !settings.isFallingSnow()) {
                continue;
            }
            Wada.get().getParticleManager().spawn(WadaParticle.SNOW,
                    bukkitPlayer.getLocation().add(0, 4, 0), 45, 8, 2, 8, bukkitPlayer);
        }
    }

    public void refresh(NewYearPlayer player) {
        if (player.getSettings() instanceof NewYearPlayerSettings settings) {
            update(player, settings.isFallingSnow());
        }
    }

    public void remove(UUID playerId) {
        disabled.remove(playerId);
    }

    public void destroy() {
        disabled.clear();
    }
}

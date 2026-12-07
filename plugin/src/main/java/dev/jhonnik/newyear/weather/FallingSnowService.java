package dev.jhonnik.newyear.weather;

import dev.jhonnik.newyear.player.NewYearModState;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.particle.ParticleHandle;
import gg.cristalix.wada.component.particle.data.ParticleEffect;
import gg.cristalix.wada.component.particle.data.sheet.SheetEffect;
import gg.cristalix.wada.component.particle.data.sheet.SheetPattern;
import gg.cristalix.wada.component.particle.data.sheet.SheetScroll;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FallingSnowService implements UpdateSettingsHandler<NewYearPlayer, SimulatorPlayerSettings> {

    private static final SheetEffect SNOW = ParticleEffect.sheets(SheetPattern.SNOW_FLAKES, SheetScroll.DRIFTING)
            .radius(16)
            .brightened();

    /**
     * Players who see the snow. The client plays it around itself, so a packet is sent only to start and to stop it.
     */
    private final Map<UUID, ParticleHandle> snow = new HashMap<>();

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

    /**
     * Starts the snow for players who became ready for it, nothing is sent to the others.
     */
    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null && player.getSettings() instanceof NewYearPlayerSettings settings) {
                update(player, settings.isFallingSnow());
            }
        }
    }

    private void update(NewYearPlayer player, boolean enabled) {
        if (!enabled) {
            restart(player.getId());
            return;
        }
        if (snow.containsKey(player.getId()) || !Boolean.TRUE.equals(player.getModStates().get(NewYearModState.WADA))) {
            return;
        }
        snow.put(player.getId(), Wada.get().getParticleManager().weather(SNOW, player.getPlayer()));
    }

    /**
     * Stops the snow of the player. If they still want it, the next tick sends it again.
     */
    public void restart(UUID playerId) {
        ParticleHandle handle = snow.remove(playerId);
        if (handle != null) {
            handle.stop();
        }
    }

    /**
     * The player left, there is nothing to send to them.
     */
    public void forget(UUID playerId) {
        snow.remove(playerId);
    }

    public void shutdown() {
        snow.values().forEach(ParticleHandle::stop);
        snow.clear();
    }
}

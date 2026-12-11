package dev.jhonnik.newyear.weather;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.jhonnik.newyear.weather.config.SnowfallConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;
import dev.matswuuu.simulator.world.SimulatorWorld;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** The client plays the snow by itself, so a message goes out only when its settings change. */
public final class FallingSnowService implements UpdateSettingsHandler<NewYearPlayer, SimulatorPlayerSettings> {

    private final ConfigSupplier<SnowfallConfig> config;
    private final MessageService messageService;

    /** Null for no snow. */
    private final Map<UUID, SnowfallPayload.Settings> sent = new HashMap<>();

    public FallingSnowService(ConfigSupplier<SnowfallConfig> config, MessageService messageService) {
        this.config = config;
        this.messageService = messageService;
    }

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

    /** Catches what has no event: a freshly loaded mod, a world change, a config reload. */
    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null && player.getSettings() instanceof NewYearPlayerSettings settings) {
                update(player, settings.isFallingSnow());
            }
        }
    }

    private void update(NewYearPlayer player, boolean wanted) {
        if (!player.isModsLoaded()) {
            return;
        }
        SnowfallConfig snowfall = config.get();
        SimulatorWorld world = player.getCurrentWorld();
        boolean enabled = wanted && world != null && !snowfall.getDisabledWorlds().contains(world.getId());
        SnowfallPayload.Settings settings = enabled ? snowfall.toSettings() : null;
        UUID id = player.getId();
        if (sent.containsKey(id) && Objects.equals(sent.get(id), settings)) {
            return;
        }
        sent.put(id, settings);
        messageService.send(player.getPlayer(), SnowfallPayload.CHANNEL, new SnowfallPayload(enabled, settings));
    }

    /** Forgets a player who left: the next session starts with nothing sent. */
    public void forget(UUID playerId) {
        sent.remove(playerId);
    }
}

package dev.jhonnik.newyear.daynight;

import dev.jhonnik.newyear.daynight.config.DayNightConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class DayNightStateSender {

    private final DayNightService dayNightService;
    private final ConfigSupplier<DayNightConfig> config;
    private final MessageService messageService;
    private final NightVignetteService nightVignetteService;

    public DayNightStateSender(
            DayNightService dayNightService,
            ConfigSupplier<DayNightConfig> config,
            MessageService messageService,
            NightVignetteService nightVignetteService
    ) {
        this.dayNightService = dayNightService;
        this.config = config;
        this.messageService = messageService;
        this.nightVignetteService = nightVignetteService;
    }

    public void sendToAll() {
        nightVignetteService.removeOfflinePlayers();
        DayNightPhase phase = dayNightService.getCurrentPhase();
        DayNightConfig dayNightConfig = config.get();

        String texturePath = phase == DayNightPhase.DAY
                ? dayNightConfig.getDayTexturePath()
                : dayNightConfig.getNightTexturePath();

        DayNightStatePayload payload = new DayNightStatePayload(
                phase,
                dayNightService.getRemainingMillis(),
                dayNightService.getPhaseDurationMillis(),
                texturePath
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            NewYearPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }
            if (Boolean.TRUE.equals(simulatorPlayer.getModStates().get("wada"))) {
                nightVignetteService.update(player, phase);
            }
            if (!simulatorPlayer.isModsLoaded()) {
                continue;
            }
            messageService.send(
                    player,
                    DayNightStatePayload.CHANNEL,
                    payload
            );
        }
    }
}

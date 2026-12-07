package dev.jhonnik.newyear.daynight;

import dev.jhonnik.newyear.daynight.config.DayNightConfig;
import dev.jhonnik.newyear.player.NewYearModState;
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
    private State sent;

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

    /**
     * The client counts down by itself, so the state goes out only when it changes: a new phase, a phase set by a
     * command or a reloaded texture. The vignette follows the phase of every player.
     */
    public void tick() {
        DayNightPhase phase = dayNightService.getCurrentPhase();
        State state = new State(phase, dayNightService.getPhaseEndsAtMillis(), texturePath(phase));
        boolean changed = !state.equals(sent);
        sent = state;

        for (Player player : Bukkit.getOnlinePlayers()) {
            NewYearPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }
            if (Boolean.TRUE.equals(simulatorPlayer.getModStates().get(NewYearModState.WADA))) {
                nightVignetteService.update(player, phase);
            }
            if (changed) {
                send(simulatorPlayer);
            }
        }
    }

    public void send(NewYearPlayer player) {
        if (!player.isModsLoaded()) {
            return;
        }
        DayNightPhase phase = dayNightService.getCurrentPhase();
        messageService.send(player.getPlayer(), DayNightStatePayload.CHANNEL, new DayNightStatePayload(
                phase,
                dayNightService.getRemainingMillis(),
                dayNightService.getPhaseDurationMillis(),
                texturePath(phase)
        ));
    }

    private String texturePath(DayNightPhase phase) {
        DayNightConfig dayNightConfig = config.get();
        return phase == DayNightPhase.DAY
                ? dayNightConfig.getDayTexturePath()
                : dayNightConfig.getNightTexturePath();
    }

    private record State(DayNightPhase phase, long endsAtMillis, String texturePath) {
    }
}

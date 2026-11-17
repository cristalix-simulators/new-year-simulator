package dev.jhonnik.newyear.daynight;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class DayNightPhaseCommand extends BukkitCommand {

    private final DayNightService dayNightService;

    public DayNightPhaseCommand(DayNightService dayNightService) {
        super("changephase");

        this.dayNightService = dayNightService;

        setPermission("simulator.daynight.set");
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        DayNightPhase previousPhase = dayNightService.getCurrentPhase();
        long previousElapsed = dayNightService.getElapsedMillis();
        long previousDuration = dayNightService.getPhaseDurationMillis();

        DayNightPhase nextPhase = previousPhase == DayNightPhase.DAY
                ? DayNightPhase.NIGHT
                : DayNightPhase.DAY;

        dayNightService.setPhase(nextPhase);
        long nextDuration = dayNightService.getPhaseDurationMillis();

        Player player = execution.getSender().getPlayer();
        player.sendMessage(
                new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.DAYNIGHT_DAY_NIGHT_PHASE_COMMAND_PHASE_SKIPPED, phaseName(previousPhase), formatTime(previousElapsed), formatTime(previousDuration), phaseName(nextPhase), formatTime(nextDuration))
        )});
    }

    private static String phaseName(DayNightPhase phase) {
        return phase == DayNightPhase.DAY ? NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_DAY : NewYearI18n.DAYNIGHT_DAY_NIGHT_HUD_NIGHT;
    }

    private static String formatTime(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds / 60) % 60;
        long seconds = totalSeconds % 60;

        return hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes, seconds)
                : String.format("%02d:%02d", minutes, seconds);
    }
}

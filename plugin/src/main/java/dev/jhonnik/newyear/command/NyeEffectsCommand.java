package dev.jhonnik.newyear.command;

import gg.cristalix.wada.component.particle.data.SpawnZone;
import java.util.Locale;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.NightVignetteService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.vignette.data.Vignette;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public final class NyeEffectsCommand extends BukkitCommand {

    private final DayNightService dayNightService;
    private final StringArgument effectArgument = StringArgument.builder()
            .name("status|snow|day|night|flash")
            .required(false)
            .build();

    public NyeEffectsCommand(DayNightService dayNightService) {
        super("nyeeffects");
        this.dayNightService = dayNightService;
        setPermission("simulator.daynight.set");
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(effectArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        NewYearPlayer simulatorPlayer = player.getBungeePlayer();
        player.sendMessage("Wada server: " + Wada.VERSION + ", phase: " + dayNightService.getCurrentPhase());
        player.sendMessage("World: " + player.getWorld().getName());
        if (simulatorPlayer == null) {
            player.sendMessage("Simulator player: missing");
        } else {
            player.sendMessage("Mods ready: " + simulatorPlayer.isModsLoaded());
            player.sendMessage("Mod states: " + simulatorPlayer.getModStates());
            player.sendMessage("Settings: " + simulatorPlayer.getSettings());
        }

        String effect = execution.getArgumentValue(effectArgument);
        if (effect == null || effect.equalsIgnoreCase("status")) {
            return;
        }
        switch (effect.toLowerCase(Locale.ROOT)) {
            case "snow" -> Wada.get().getParticleManager().repeat(
                    WadaParticle.SNOW, player.getLocation().add(0, 4, 0),
                    SpawnZone.cube(8, 2, 8),
                    45, 20, 10, player);
            case "day" -> NightVignetteService.show(player, DayNightPhase.DAY);
            case "night" -> NightVignetteService.show(player, DayNightPhase.NIGHT);
            case "flash" -> Wada.get().getVignetteHighlighter().show(Vignette.builder()
                    .color(Palette.RED_62).build(), player);
            default -> {
                player.sendMessage("Usage: /nyeeffects [status|snow|day|night|flash]");
                return;
            }
        }
        player.sendMessage("Sent effect: " + effect);
    }
}

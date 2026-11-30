package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

/**
 * {@code /abuse start <id>}, {@code /abuse roll}, {@code /abuse stop} and the {@code forcestart} and
 * {@code forceroll} variants that ignore the cooldown and replace a running abuse.
 * Admin commands are never queued, unlike paid roulette spins.
 */
@Slf4j
public class AbuseCommand extends BukkitCommand {

    public AbuseCommand(AbuseClientService abuseService, ConfigSupplier<AbuseConfig> config) {
        super("abuse");
        AbuseConfig abuseConfig = config.get();
        addSubCommand(new Start("start", false, abuseService, abuseConfig.getStartPermission()));
        addSubCommand(new Start("forcestart", true, abuseService, abuseConfig.getStartPermission()));
        addSubCommand(new Roll("roll", false, abuseService, abuseConfig.getStartPermission()));
        addSubCommand(new Roll("forceroll", true, abuseService, abuseConfig.getStartPermission()));
        addSubCommand(new Stop(abuseService, abuseConfig.getStopPermission()));
    }

    private static final class Start extends BukkitCommand {

        private final StringArgument idArgument = StringArgument.builder()
                .name("id")
                .build();
        private final boolean force;
        private final AbuseClientService abuseService;

        Start(String name, boolean force, AbuseClientService abuseService, String permission) {
            super(name);
            this.force = force;
            this.abuseService = abuseService;
            setPermission(permission);
            setAllowedExecutors(CommandExecutorType.PLAYER);
            setArguments(idArgument);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            Player player = execution.getSender().getPlayer();
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

            abuseService.request(AbuseRequestPayload.Action.START, execution.getArgumentValue(idArgument), force, simulatorPlayer.getId())
                    .thenAccept(response -> player.sendMessage(describe(abuseService, response)))
                    .exceptionally(e -> {
                        log.error("Abuse start request failed. abuseId={}, force={}", execution.getArgumentValue(idArgument), force, e);
                        player.sendMessage("Abuse service is unavailable: " + e);
                        return null;
                    });
        }

    }

    /**
     * Rolls the roulette without payment. Unlike a paid spin it is never queued.
     */
    private static final class Roll extends BukkitCommand {

        private final boolean force;
        private final AbuseClientService abuseService;

        Roll(String name, boolean force, AbuseClientService abuseService, String permission) {
            super(name);
            this.force = force;
            this.abuseService = abuseService;
            setPermission(permission);
            setAllowedExecutors(CommandExecutorType.PLAYER);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            Player player = execution.getSender().getPlayer();
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

            abuseService.request(AbuseRequestPayload.Action.ROLL, null, force, simulatorPlayer.getId())
                    .thenAccept(response -> player.sendMessage(describe(abuseService, response)))
                    .exceptionally(e -> {
                        log.error("Abuse roll request failed. force={}", force, e);
                        player.sendMessage("Abuse service is unavailable: " + e);
                        return null;
                    });
        }

    }

    private static final class Stop extends BukkitCommand {

        private final AbuseClientService abuseService;

        Stop(AbuseClientService abuseService, String permission) {
            super("stop");
            this.abuseService = abuseService;
            setPermission(permission);
            setAllowedExecutors(CommandExecutorType.PLAYER);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            Player player = execution.getSender().getPlayer();
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

            abuseService.request(AbuseRequestPayload.Action.STOP, null, false, simulatorPlayer.getId())
                    .thenAccept(response -> player.sendMessage(describe(abuseService, response)))
                    .exceptionally(e -> {
                        log.error("Abuse stop request failed.", e);
                        player.sendMessage("Abuse service is unavailable: " + e);
                        return null;
                    });
        }

    }

    /**
     * Turns the service status into an admin readable answer.
     */
    private static String describe(AbuseClientService abuseService, String response) {
        return switch (response) {
            case "started" -> "Started.";
            case "stopped" -> "Stopped. The cooldown has started.";
            case "busy" -> "An abuse is running or rolling. Use the force variant to replace it.";
            case "cooldown" -> "Cooldown is active, " + cooldownLeft(abuseService)
                    + " left. Use the force variant to ignore it.";
            case "unknown" -> "No such abuse, or none is configured.";
            case "not-running" -> "No abuse is running.";
            case "disabled" -> "Abuses are disabled in the config.";
            default -> "Abuse service answered: " + response;
        };
    }

    private static String cooldownLeft(AbuseClientService abuseService) {
        long seconds = Math.max(0, (abuseService.getSnapshot().getCooldownUntil() - System.currentTimeMillis()) / 1000);
        return seconds / 60 + "m " + seconds % 60 + "s";
    }

}

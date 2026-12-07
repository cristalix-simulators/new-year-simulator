package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

import java.util.concurrent.TimeUnit;

/**
 * {@code /abuse start <id>}, {@code /abuse roll}, {@code /abuse stop} and the {@code forcestart} and
 * {@code forceroll} variants that ignore the cooldown and replace a running abuse.
 */
@Slf4j
public class AbuseCommand extends BukkitCommand {

    private final Start start;
    private final Start forceStart;
    private final Roll roll;
    private final Roll forceRoll;
    private final Stop stop;
    private final ConfigSupplier<AbuseConfig> config;

    public AbuseCommand(AbuseClientService abuseService, ConfigSupplier<AbuseConfig> config) {
        super("abuse");
        this.config = config;
        this.start = new Start("start", false, abuseService, config);
        this.forceStart = new Start("forcestart", true, abuseService, config);
        this.roll = new Roll("roll", false, abuseService);
        this.forceRoll = new Roll("forceroll", true, abuseService);
        this.stop = new Stop(abuseService);
        addSubCommand(start);
        addSubCommand(forceStart);
        addSubCommand(roll);
        addSubCommand(forceRoll);
        addSubCommand(stop);
        applyPermissions();
    }

    /**
     * Called again after a reload of the abuse config.
     */
    public void applyPermissions() {
        AbuseConfig current = config.get();
        start.setPermission(current.getStartPermission());
        forceStart.setPermission(current.getStartPermission());
        roll.setPermission(current.getStartPermission());
        forceRoll.setPermission(current.getStartPermission());
        stop.setPermission(current.getStopPermission());
    }

    private static final class Start extends BukkitCommand {

        private final StringArgument idArgument;
        private final boolean force;
        private final AbuseClientService abuseService;

        Start(String name, boolean force, AbuseClientService abuseService, ConfigSupplier<AbuseConfig> config) {
            super(name);
            this.force = force;
            this.abuseService = abuseService;
            this.idArgument = StringArgument.builder()
                    .name("id")
                    .tabCompleter((_, input) -> config.get().getAbuses().stream()
                            .map(AbuseProperties::getId)
                            .filter(id -> id.startsWith(input.toLowerCase()))
                            .toList())
                    .build();
            setAllowedExecutors(CommandExecutorType.PLAYER);
            setArguments(idArgument);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            send(abuseService, execution.getSender().getPlayer(), AbuseRequestPayload.Action.START,
                    execution.getArgumentValue(idArgument), force);
        }

    }

    private static final class Roll extends BukkitCommand {

        private final boolean force;
        private final AbuseClientService abuseService;

        Roll(String name, boolean force, AbuseClientService abuseService) {
            super(name);
            this.force = force;
            this.abuseService = abuseService;
            setAllowedExecutors(CommandExecutorType.PLAYER);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            send(abuseService, execution.getSender().getPlayer(), AbuseRequestPayload.Action.ROLL,
                    null, force);
        }

    }

    private static final class Stop extends BukkitCommand {

        private final AbuseClientService abuseService;

        Stop(AbuseClientService abuseService) {
            super("stop");
            this.abuseService = abuseService;
            setAllowedExecutors(CommandExecutorType.PLAYER);
        }

        @Override
        protected void onHandle(BukkitCommandExecution execution) {
            send(abuseService, execution.getSender().getPlayer(), AbuseRequestPayload.Action.STOP,
                    null, false);
        }

    }

    private static void send(AbuseClientService abuseService,
                             Player player,
                             AbuseRequestPayload.Action action,
                             String abuseId,
                             boolean force) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) {
            return;
        }

        abuseService.request(action, abuseId, force, simulatorPlayer.getId())
                .whenComplete((response, error) -> MinecraftServer.SERVER.postToMainThread(() -> {
                    if (error != null) {
                        log.error("Abuse request failed. action={}, abuseId={}, force={}", action, abuseId, force, error);
                        NotificationService.send(simulatorPlayer, NewYearI18n.ABUSE_COMMAND_UNAVAILABLE);
                        return;
                    }
                    answer(abuseService, simulatorPlayer, response);
                }));
    }

    private static void answer(AbuseClientService abuseService, SimulatorPlayer player, AbuseResponse response) {
        switch (response) {
            case STARTED -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_STARTED);
            case STOPPED -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_STOPPED);
            case BUSY -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_BUSY);
            case COOLDOWN -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_COOLDOWN,
                    TimeUtils.formatClock(TimeUnit.MILLISECONDS, Math.max(0,
                            abuseService.getSnapshot().getCooldownUntil() - System.currentTimeMillis())));
            case UNKNOWN -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_UNKNOWN);
            case NOT_RUNNING -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_NOT_RUNNING);
            case DISABLED -> NotificationService.send(player, NewYearI18n.ABUSE_COMMAND_DISABLED);
        }
    }

}

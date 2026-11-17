package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.online.IOnlineService;
import ru.cristalix.core.realm.RealmId;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class NyeOnlineCommand extends BukkitCommand {

    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final int BREAKDOWN_LIMIT = 1000;

    private final IOnlineService online;
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder().name(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_ARG_NICK).build();
    private final StringArgument monthArgument = StringArgument.builder().name(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_ARG_MONTH).required(false).build();

    public NyeOnlineCommand(IOnlineService online) {
        super("nyeonline");
        this.online = online;
        setPermission("newyear.online");
        setArguments(targetArgument, monthArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        UUID playerId = execution.getArgumentValue(targetArgument);
        var sender = execution.getSender();
        String targetName = execution.getArguments()[0];
        if (playerId == null) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_PLAYER_NOT_FOUND)});
            return;
        }
        Instant now = Instant.now();
        String input = execution.getArgumentValue(monthArgument);
        YearMonth month;
        try {
            month = input == null || input.isBlank()
                    ? YearMonth.now(ZONE) : YearMonth.parse(input, MONTH);
        } catch (DateTimeParseException exception) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_USAGE)});
            return;
        }
        Instant from = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
        Instant to = end.isAfter(now) ? now : end;
        if (!from.isBefore(to)) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_FUTURE_MONTH)});
            return;
        }
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_LOADING, targetName, MONTH.format(month)))});
        try {
            online.getPlayerOnline(playerId, from, to)
                    .thenCombine(online.getPlayerRealmsBreakdown(playerId, from, to, BREAKDOWN_LIMIT),
                            Report::new)
                    .orTimeout(15, TimeUnit.SECONDS)
                    .whenCompleteAsync((report, error) -> {
                        if (error != null) {
                            log.error("Failed to load monthly online. playerId={}, month={}", playerId, month, error);
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_LOAD_FAILED)});
                            return;
                        }
                        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_HEADER, targetName, MONTH.format(month), ZONE))});
                        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_TOTAL, duration(report.total())))});
                        Map<String, Long> modes = new HashMap<>();
                        report.realms().forEach((realm, seconds) -> {
                            if (seconds == null || seconds <= 0) {
                                return;
                            }
                            String type;
                            try {
                                type = RealmId.of(realm).getTypeName();
                            } catch (IllegalArgumentException exception) {
                                type = realm;
                            }
                            modes.merge(type, seconds, Long::sum);
                        });
                        if (modes.isEmpty()) {
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_NO_MODE_DATA)});
                        } else {
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_BY_MODE)});
                            modes.entrySet().stream()
                                    .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                                    .forEach(entry -> sender.sendMessage("§f" + entry.getKey() + ": §e" + duration(entry.getValue())));
                        }
                        if (report.realms().size() >= BREAKDOWN_LIMIT) {
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_REALM_LIMIT, BREAKDOWN_LIMIT))});
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to request monthly online. playerId={}, month={}", playerId, month, exception);
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_REQUEST_FAILED)});
        }
    }

    private static String duration(long seconds) {
        return SimulatorI18n.of(NewYearI18n.COMMAND_NYE_ONLINE_COMMAND_DURATION_HMS, seconds/3600, seconds%3600/60, seconds%60);
    }

    private record Report(long total, Map<String, Long> realms) {
    }
}

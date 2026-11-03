package dev.jhonnik.newyear.command;

import lombok.extern.slf4j.Slf4j;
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
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder().name("ник").build();
    private final StringArgument monthArgument = StringArgument.builder().name("ММ.ГГГГ").required(false).build();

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
            sender.sendMessage("§cИгрок не найден.");
            return;
        }
        Instant now = Instant.now();
        String input = execution.getArgumentValue(monthArgument);
        YearMonth month;
        try {
            month = input == null || input.isBlank()
                    ? YearMonth.now(ZONE) : YearMonth.parse(input, MONTH);
        } catch (DateTimeParseException exception) {
            sender.sendMessage("§cФормат: /nyeonline <ник> [ММ.ГГГГ], например 10.2026");
            return;
        }
        Instant from = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
        Instant to = end.isAfter(now) ? now : end;
        if (!from.isBefore(to)) {
            sender.sendMessage("§cНельзя запросить статистику за будущий месяц.");
            return;
        }
        sender.sendMessage("\n§7Загружаю статистику " + targetName + " за " + MONTH.format(month) + "...");
        try {
            online.getPlayerOnline(playerId, from, to)
                    .thenCombine(online.getPlayerRealmsBreakdown(playerId, from, to, BREAKDOWN_LIMIT),
                            Report::new)
                    .orTimeout(15, TimeUnit.SECONDS)
                    .whenCompleteAsync((report, error) -> {
                        if (error != null) {
                            log.error("Failed to load monthly online. playerId={}, month={}", playerId, month, error);
                            sender.sendMessage("§cНе удалось получить статистику онлайна.");
                            return;
                        }
                        sender.sendMessage("§6Онлайн " + targetName + " за "  + MONTH.format(month) + " §7(" + ZONE + ")");
                        sender.sendMessage("§fВсего на проекте: §a" + duration(report.total()));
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
                            sender.sendMessage("§7За этот месяц нет данных по режимам.");
                        } else {
                            sender.sendMessage("§6По режимам:");
                            modes.entrySet().stream()
                                    .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                                    .forEach(entry -> sender.sendMessage("§f" + entry.getKey() + ": §e" + duration(entry.getValue())));
                        }
                        if (report.realms().size() >= BREAKDOWN_LIMIT) {
                            sender.sendMessage("§7Разбивка ограничена первыми " + BREAKDOWN_LIMIT + " реалмами.");
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to request monthly online. playerId={}, month={}", playerId, month, exception);
            sender.sendMessage("§cНе удалось запросить статистику онлайна.");
        }
    }

    private static String duration(long seconds) {
        return seconds / 3600 + " ч " + seconds % 3600 / 60 + " мин " + seconds % 60 + " с";
    }

    private record Report(long total, Map<String, Long> realms) {
    }
}

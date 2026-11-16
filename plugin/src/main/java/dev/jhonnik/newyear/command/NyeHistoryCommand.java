package dev.jhonnik.newyear.command;

import java.util.Objects;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.locate.ILocateService;
import ru.cristalix.core.online.IOnlineService;
import ru.cristalix.core.online.data.DeltaAction;
import ru.cristalix.core.online.data.PlayerTransition;
import ru.cristalix.core.realm.RealmId;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class NyeHistoryCommand extends BukkitCommand {

    private static final int[] HISTORY_DAYS = {1, 7, 30, 365};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM")
            .withZone(ZoneId.of("Europe/Moscow"));

    private final IOnlineService online;
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder().name("ник").build();
    private final StringArgument countArgument = StringArgument.builder().name("количество").build();

    public NyeHistoryCommand(IOnlineService online) {
        super("nye-history");
        this.online = online;
        setPermission("newyear.online");
        setArguments(targetArgument, countArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        var sender = execution.getSender();
        UUID playerId = execution.getArgumentValue(targetArgument);
        if (playerId == null) {
            sender.sendMessage("§cИгрок не найден.");
            return;
        }

        int count;
        try {
            count = Integer.parseInt(execution.getArgumentValue(countArgument));
        } catch (NumberFormatException exception) {
            sender.sendMessage("§cКоличество должно быть целым числом от 1 до 1000.");
            return;
        }
        if (count < 1 || count > 1000) {
            sender.sendMessage("§cКоличество должно быть от 1 до 1000.");
            return;
        }

        String name = execution.getArguments()[0];
        Instant now = Instant.now();
        sender.sendMessage("§7Загружаю последние посещения реалмов §f" + name + "§7...");

        try {
            CompletableFuture<Presence> presence = ILocateService.get().findPlayer(playerId)
                    .thenApply(realm -> new Presence(true, realm))
                    .completeOnTimeout(new Presence(false, null), 2, TimeUnit.SECONDS)
                    .exceptionally(error -> new Presence(false, null));

            loadVisits(playerId, now, count, 0, List.of(), now.plusSeconds(10))
                    .thenCombine(presence, Report::new)
                    .orTimeout(10, TimeUnit.SECONDS)
                    .whenCompleteAsync((report, error) -> {
                        if (error != null) {
                            log.error("Failed to load realm history. playerId={}", playerId, error);
                            sender.sendMessage("§cНе удалось получить историю перемещений.");
                            return;
                        }
                        sender.sendMessage("§6Последние посещения §f" + name + " §7(" + report.visits().size()
                                + ", время МСК)");
                        if (report.visits().isEmpty()) {
                            sender.sendMessage("§7История за последний год не найдена.");
                            return;
                        }
                        for (Visit visit : report.visits()) {
                            boolean current = visit.left() == null && report.presence().known()
                                    && visit.realm().equals(report.presence().realm());
                            String end = visit.left() != null ? "§7" + DATE.format(visit.left())
                                    : current ? "§aсейчас онлайн" : "§7выход не записан";
                            String duration = visit.left() != null ? duration(visit.joined(), visit.left())
                                    : current ? duration(visit.joined(), Instant.now()) : "нет данных";
                            sender.sendMessage("§f" + DATE.format(visit.joined()) + " §8— " + end);
                            sender.sendMessage("§7  Сервер §8» §e" + visit.realm().getRealmName()
                                    + " §7(" + duration + ")");
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to request realm history. playerId={}", playerId, exception);
            sender.sendMessage("§cНе удалось запросить историю перемещений.");
        }
    }

    private CompletableFuture<List<Visit>> loadVisits(
            UUID playerId,
            Instant now,
            int count,
            int window,
            List<PlayerTransition> recent,
            Instant deadline
    ) {
        if (Instant.now().isAfter(deadline)) {
            return CompletableFuture.failedFuture(new TimeoutException());
        }
        Instant from = now.minus(Duration.ofDays(HISTORY_DAYS[window]));
        Instant to = window == 0 ? now : now.minus(Duration.ofDays(HISTORY_DAYS[window - 1]));
        return online.getPlayerTransitions(playerId, from, to).thenCompose(history -> {
            List<PlayerTransition> events = new ArrayList<>(recent);
            if (history != null) {
                events.addAll(history);
            }
            List<Visit> visits = toVisits(events, now);
            if (visits.size() >= count || window == HISTORY_DAYS.length - 1) {
                return CompletableFuture.completedFuture(visits.stream().limit(count).toList());
            }
            return loadVisits(playerId, now, count, window + 1, events, deadline);
        });
    }

    private static List<Visit> toVisits(List<PlayerTransition> events, Instant now) {
        List<Visit> visits = new ArrayList<>();
        Instant joined = null;
        RealmId realm = null;
        Instant previousTime = null;
        RealmId previousRealm = null;
        DeltaAction previousAction = null;

        for (PlayerTransition event : events.stream()
                .filter(value -> value != null && value.getTimestamp() != null && value.getAction() != null
                        && !value.getTimestamp().isAfter(now))
                .sorted(Comparator.comparing(PlayerTransition::getTimestamp))
                .toList()) {
            if (event.getTimestamp().equals(previousTime) && event.getAction() == previousAction
                    && Objects.equals(event.getRealm(), previousRealm)) {
                continue;
            }
            previousTime = event.getTimestamp();
            previousRealm = event.getRealm();
            previousAction = event.getAction();

            if (joined != null && realm != null) {
                visits.add(new Visit(realm, joined, event.getTimestamp()));
            }
            joined = null;
            realm = null;
            if (event.getAction() == DeltaAction.JOIN || event.getAction() == DeltaAction.SWITCH) {
                joined = event.getTimestamp();
                realm = event.getRealm();
            }
        }
        if (joined != null && realm != null) {
            visits.add(new Visit(realm, joined, null));
        }
        visits.sort(Comparator.comparing(Visit::joined).reversed());
        return visits;
    }

    private static String duration(Instant from, Instant to) {
        long seconds = Math.max(0, Duration.between(from, to).getSeconds());
        if (seconds >= 3600) {
            return seconds / 3600 + "ч " + seconds % 3600 / 60 + "м " + seconds % 60 + "с";
        }
        return seconds >= 60 ? seconds / 60 + "м " + seconds % 60 + "с" : seconds + "с";
    }

    private record Visit(RealmId realm, Instant joined, Instant left) {}
    private record Presence(boolean known, RealmId realm) {}
    private record Report(List<Visit> visits, Presence presence) {}
}

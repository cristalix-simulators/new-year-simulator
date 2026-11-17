package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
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
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder().name(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_ARG_NICK).build();
    private final StringArgument countArgument = StringArgument.builder().name("i18n.simulator.shop.quantity").build();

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
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_PLAYER_NOT_FOUND)});
            return;
        }

        int count;
        try {
            count = Integer.parseInt(execution.getArgumentValue(countArgument));
        } catch (NumberFormatException exception) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_AMOUNT_INTEGER)});
            return;
        }
        if (count < 1 || count > 1000) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_AMOUNT_RANGE)});
            return;
        }

        String name = execution.getArguments()[0];
        Instant now = Instant.now();
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_LOADING, name))});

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
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_LOAD_FAILED)});
                            return;
                        }
                        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_HEADER, name, report.visits().size()))});
                        if (report.visits().isEmpty()) {
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_EMPTY)});
                            return;
                        }
                        for (Visit visit : report.visits()) {
                            boolean current = visit.left() == null && report.presence().known()
                                    && visit.realm().equals(report.presence().realm());
                            String end = visit.left() != null ? "§7" + DATE.format(visit.left())
                                    : current ? NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_ONLINE_NOW : NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_NO_EXIT;
                            String duration = visit.left() != null ? duration(visit.joined(), visit.left())
                                    : current ? duration(visit.joined(), Instant.now()) : NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_NO_DATA;
                            sender.sendMessage("§f" + DATE.format(visit.joined()) + " §8— " + end);
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_SERVER_LINE, visit.realm().getRealmName(), duration))});
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to request realm history. playerId={}", playerId, exception);
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_REQUEST_FAILED)});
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
            return SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_DURATION_HMS, seconds/3600, seconds%3600/60, seconds%60);
        }
        return seconds >= 60 ? SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_DURATION_MS, seconds/60, seconds%60) : SimulatorI18n.of(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_DURATION_S, seconds);
    }

    private record Visit(RealmId realm, Instant joined, Instant left) {}
    private record Presence(boolean known, RealmId realm) {}
    private record Report(List<Visit> visits, Presence presence) {}
}

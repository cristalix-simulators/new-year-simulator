package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.locate.ILocateService;
import ru.cristalix.core.network.packages.online.repl.OnlineSnapshotRequestPackage;
import ru.cristalix.core.online.IOnlineService;
import ru.cristalix.core.online.data.DeltaAction;
import ru.cristalix.core.online.data.PlayerTransition;
import ru.cristalix.core.permissions.IGroup;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmInfo;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;


@Slf4j
public final class NyeStaffCommand extends BukkitCommand {

    private static final int[] HISTORY_DAYS = {1, 3, 7, 30, 365};
    private static final int GROUP_BATCH_SIZE = 128;
    private final AtomicBoolean running = new AtomicBoolean();

    private final IOnlineService online;
    private final StringArgument filterArgument = StringArgument.builder()
            .name(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_ARG_HINT).required(false).build();

    public NyeStaffCommand(IOnlineService online) {
        super("nye-staff");
        this.online = online;
        setPermission("newyear.staff");
        setArguments(filterArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        var sender = execution.getSender();
        String input = execution.getArgumentValue(filterArgument);
        if (input != null && (input.equalsIgnoreCase("help") || input.equals("?"))) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_HELP_ALL)});
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_HELP_FILTER)});
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_HELP_HERE)});
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_HELP_TIME)});
            return;
        }
        if (online == null || IRealmService.get() == null) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_SERVICE_UNAVAILABLE)});
            return;
        }
        if (IPermissionService.get() == null) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_PERMISSIONS_MISSING)});
            return;
        }
        String filter = input == null || input.equalsIgnoreCase("all") ? "" : input.trim().toUpperCase(Locale.ROOT);
        boolean exact = false;
        if (filter.equals("HERE")) {
            RealmInfo current = IRealmService.get() == null ? null : IRealmService.get().getCurrentRealmInfo();
            if (current == null) {
                sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_CURRENT_REALM_UNKNOWN)});
                return;
            }
            filter = current.getRealmId().getRealmName();
            exact = true;
        } else if (!filter.isEmpty()) {
            if (filter.endsWith("*")) filter = filter.substring(0, filter.length() - 1);
            else exact = filter.matches(".*-\\d+$");
        }
        String realmFilter = filter;
        boolean exactRealm = exact;
        String search = realmFilter.isEmpty() ? NewYearI18n.COMMAND_NYE_STAFF_COMMAND_ALL_REALMS
                : exactRealm ? SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_REALM, realmFilter) : SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_PREFIX, realmFilter);
        if (!running.compareAndSet(false, true)) {
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_SEARCH_IN_PROGRESS)});
            return;
        }
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_SEARCHING, search))});
        try {
            loadPlayers(realmFilter, exactRealm)
                    .orTimeout(8, TimeUnit.SECONDS)
                    .whenCompleteAsync((players, error) -> {
                        if (error != null) {
                            running.set(false);
                            log.error("Failed to locate online players. filter={}", realmFilter, error);
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_PLAYERS_FAILED)});
                            return;
                        }
                        listStaff(execution, realmFilter, exactRealm, players);
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            running.set(false);
            log.error("Failed to locate online players. filter={}", realmFilter, exception);
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_ONLINE_REQUEST_FAILED)});
        }
    }

    private CompletableFuture<Map<UUID, RealmId>> loadPlayers(String filter, boolean exact) {
        if (exact && ILocateService.get() != null) {
            RealmId realm = RealmId.of(filter);
            return ILocateService.get().getPlayersOnRealm(realm).thenApply(ids -> {
                Map<UUID, RealmId> players = new HashMap<>();
                for (UUID id : ids) players.put(id, realm);
                return players;
            });
        }
        return CoreApi.get().getSocketClient()
                .<OnlineSnapshotRequestPackage>writeAndAwaitResponse(new OnlineSnapshotRequestPackage())
                .thenApply(snapshot -> {
                    if (!snapshot.isSuccess() || snapshot.getOnlinePlayers() == null)
                        throw new IllegalStateException(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_SNAPSHOT_MISSING, snapshot.getErrorMessage()));
                    return snapshot.getOnlinePlayers();
                });
    }

    private CompletableFuture<List<IPermissionContext>> loadContexts(List<UUID> ids) {
        List<List<UUID>> batches = new ArrayList<>();
        for (int offset = 0; offset < ids.size(); offset += GROUP_BATCH_SIZE)
            batches.add(new ArrayList<>(ids.subList(offset, Math.min(ids.size(), offset + GROUP_BATCH_SIZE))));
        return mapLimited(batches, 2, batch -> IPermissionService.get().getPermissionContextList(batch)
                        .orTimeout(8, TimeUnit.SECONDS))
                .thenApply(results -> results.stream().flatMap(List::stream).toList());
    }

    private void listStaff(BukkitCommandExecution execution, String filter, boolean exact, Map<UUID, RealmId> players) {
        var sender = execution.getSender();
        Map<UUID, LocationSnapshot> locations = new HashMap<>();
        IRealmService realms = IRealmService.get();
        for (var player : players.entrySet()) {
            UUID id = player.getKey();
            RealmId realm = player.getValue();
            if (realm == null) continue;
            String realmName = realm.getRealmName();
            if (exact ? !realmName.equalsIgnoreCase(filter) : !realmName.toUpperCase(Locale.ROOT).startsWith(filter)) continue;
            RealmInfo info = realms == null ? null : realms.getRealmById(realm);
            String group = info == null ? null : info.getGroupName();
            if (group == null || group.isBlank()) group = realm.getTypeName();
            locations.put(id, new LocationSnapshot(realm, group));
        }
        if (locations.isEmpty()) {
            running.set(false);
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_NOBODY)});
            return;
        }
        try {
            loadContexts(new ArrayList<>(locations.keySet()))
                    .thenCompose(contexts -> {
                        List<Supplier<CompletableFuture<StaffEntry>>> requests = new ArrayList<>();
                        Instant historyDeadline = Instant.now().plusSeconds(5);
                        for (IPermissionContext context : contexts) {
                            if (context == null) continue;
                            IGroup staff = context.getStaffGroup();
                            LocationSnapshot location = locations.get(context.getId());
                            if (staff == null || !staff.isStaffGroup() || staff.isDefault() || location == null) continue;
                            String name = context.getRawUsername();
                            if (name == null || name.isBlank()) name = context.getId().toString();
                            String finalName = name;
                            String displayName = context.toDisplayName(finalName);
                            requests.add(() -> {
                                Instant requestedAt = Instant.now();
                                long remaining = Math.min(2000, Duration.between(requestedAt, historyDeadline).toMillis());
                                if (remaining <= 0) return CompletableFuture.completedFuture(new StaffEntry(
                                        context.getId(), finalName, displayName, location, null, null));
                                return loadSession(context.getId(), location.realm(), requestedAt,
                                            requestedAt.plusMillis(remaining), 0, List.of())
                                    .completeOnTimeout(new Session(null, null), remaining, TimeUnit.MILLISECONDS)
                                    .exceptionally(error -> new Session(null, null))
                                    .thenApply(session -> new StaffEntry(context.getId(), finalName, displayName, location,
                                            session.joined(), session.realmJoined()));
                            });
                        }
                        return mapLimited(requests, 4, Supplier::get);
                    })
                    .whenCompleteAsync((entries, error) -> {
                        running.set(false);
                        if (error != null) {
                            log.error("Failed to list online staff", error);
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_LIST_FAILED)});
                            return;
                        }
                        Map<String, List<StaffEntry>> groups = new TreeMap<>();
                        for (StaffEntry entry : entries) {
                            groups.computeIfAbsent(entry.location().group(), ignored -> new ArrayList<>()).add(entry);
                        }
                        int count = groups.values().stream().mapToInt(List::size).sum();
                        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_HEADER, count))});
                        if (entries.isEmpty()) {
                            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_NOT_FOUND)});
                            return;
                        }
                        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_LEGEND)});
                        Instant now = Instant.now();
                        for (var group : groups.entrySet()) {
                            sender.sendMessage("§6" + group.getKey() + " §7(" + group.getValue().size() + ")");
                            Map<RealmId, List<StaffEntry>> realmGroups = new TreeMap<>(
                                    Comparator.comparing(RealmId::getTypeName).thenComparingInt(RealmId::getId));
                            for (StaffEntry entry : group.getValue()) {
                                realmGroups.computeIfAbsent(entry.location().realm(), ignored -> new ArrayList<>()).add(entry);
                            }
                            for (var realm : realmGroups.entrySet()) {
                                sender.sendMessage(realmHeading(realm.getKey(), realm.getValue().size()));
                                realm.getValue().sort(Comparator.comparing(StaffEntry::name, String.CASE_INSENSITIVE_ORDER));
                                for (StaffEntry entry : realm.getValue()) {
                                    sender.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_ENTRY, entry.displayName(), elapsed(entry.joined(),now), elapsed(entry.realmJoined(),now)))});
                                }
                            }
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            running.set(false);
            log.error("Failed to request online staff", exception);
            sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_LIST_REQUEST_FAILED)});
        }
    }

    private static <T, R> CompletableFuture<List<R>> mapLimited(List<T> items, int parallelism,
                                                               Function<T, CompletableFuture<R>> task) {
        List<R> results = new ArrayList<>(Collections.nCopies(items.size(), null));
        AtomicInteger next = new AtomicInteger();
        AtomicBoolean failed = new AtomicBoolean();
        List<CompletableFuture<Void>> workers = new ArrayList<>();
        for (int i = 0; i < Math.min(parallelism, items.size()); i++)
            workers.add(loadNext(items, results, next, failed, task));
        return CompletableFuture.allOf(workers.toArray(new CompletableFuture<?>[0])).thenApply(ignored -> results);
    }

    private static <T, R> CompletableFuture<Void> loadNext(List<T> items, List<R> results, AtomicInteger next,
                                                          AtomicBoolean failed, Function<T, CompletableFuture<R>> task) {
        if (failed.get()) return CompletableFuture.completedFuture(null);
        int index = next.getAndIncrement();
        if (index >= items.size()) return CompletableFuture.completedFuture(null);
        try {
            return task.apply(items.get(index)).thenCompose(value -> {
                results.set(index, value);
                return loadNext(items, results, next, failed, task);
            }).whenComplete((ignored, error) -> {
                if (error != null) failed.set(true);
            });
        } catch (RuntimeException exception) {
            failed.set(true);
            return CompletableFuture.failedFuture(exception);
        }
    }

    private CompletableFuture<Session> loadSession(UUID id, RealmId realm, Instant now, Instant deadline, int window,
                                                    List<PlayerTransition> recent) {
        if (!Instant.now().isBefore(deadline)) {
            return CompletableFuture.completedFuture(new Session(null, null));
        }
        Instant from = now.minus(Duration.ofDays(HISTORY_DAYS[window]));
        Instant to = window == 0 ? now : now.minus(Duration.ofDays(HISTORY_DAYS[window - 1]));
        return online.getPlayerTransitions(id, from, to).thenCompose(history -> {
            List<PlayerTransition> events = new ArrayList<>(recent);
            if (history != null) events.addAll(history);
            events.removeIf(event -> event == null || event.getTimestamp() == null || event.getTimestamp().isAfter(now));
            events.sort(Comparator.comparing(PlayerTransition::getTimestamp));
            Instant joined = null;
            Instant realmJoined = null;
            boolean left = false;
            for (PlayerTransition event : events) {
                if (event.getAction() == DeltaAction.LEAVE) {
                    joined = null;
                    realmJoined = null;
                    left = true;
                } else if (event.getAction() == DeltaAction.JOIN) {
                    joined = event.getTimestamp();
                    realmJoined = realm.equals(event.getRealm()) || "BUNG".equalsIgnoreCase(realm.getTypeName()) ? joined : null;
                } else if (event.getAction() == DeltaAction.SWITCH) {
                    realmJoined = realm.equals(event.getRealm()) ? event.getTimestamp() : null;
                }
            }
            if (joined != null || left || window == HISTORY_DAYS.length - 1 || !Instant.now().isBefore(deadline))
                return CompletableFuture.completedFuture(new Session(joined, realmJoined));
            return loadSession(id, realm, now, deadline, window + 1, events);
        });
    }

    private static BaseComponent[] realmHeading(RealmId realm, int count) {
        RealmInfo info = IRealmService.get() == null ? null : IRealmService.get().getRealmById(realm);
        String title = info == null ? realm.getRealmName() : info.getReadableName();
        if (title == null || title.isBlank()) title = realm.getRealmName();
        TextComponent realmText = new TextComponent(TextComponent.fromLegacyText("§c" + realm.getRealmName()));
        realmText.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText("§f" + title)));
        TextComponent line = new TextComponent();
        line.addExtra(new TextComponent(TextComponent.fromLegacyText("§7  ▸ ")));
        line.addExtra(realmText);
        line.addExtra(new TextComponent(TextComponent.fromLegacyText(
                SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_GROUP_STAFF, count))));
        return new BaseComponent[]{line};
    }

    private static String elapsed(Instant from, Instant to) {
        if (from == null) return NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_NO_DATA;
        long seconds = Math.max(0, Duration.between(from, to).getSeconds());
        return SimulatorI18n.of(NewYearI18n.COMMAND_NYE_STAFF_COMMAND_DURATION_HM, seconds/3600, seconds%3600/60);
    }

    private record LocationSnapshot(RealmId realm, String group) {}
    private record StaffEntry(UUID id, String name, String displayName, LocationSnapshot location, Instant joined, Instant realmJoined) {}
    private record Session(Instant joined, Instant realmJoined) {}
}

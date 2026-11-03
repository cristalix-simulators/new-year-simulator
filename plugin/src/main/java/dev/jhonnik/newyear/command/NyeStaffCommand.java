package dev.jhonnik.newyear.command;

import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.locate.ILocateService;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class NyeStaffCommand extends BukkitCommand {

    private static final int[] HISTORY_DAYS = {1, 3, 7, 30, 365};

    private final IOnlineService online;
    private final StringArgument filterArgument = StringArgument.builder()
            .name("реалм|префикс|here|all|help").required(false).build();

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
            sender.sendMessage("§6/nye-staff §7: весь персонал онлайн по группам реалмов");
            sender.sendMessage("§6/nye-staff <реалм или префикс> §7: фильтр, например ARCL или ARCL-1*");
            sender.sendMessage("§6/nye-staff here §7: персонал на текущем сервере");
            sender.sendMessage("§7Время: текущая сессия на проекте и пребывание на текущем реалме.");
            return;
        }
        if (ILocateService.get() == null || IRealmService.get() == null) {
            sender.sendMessage("§cСервис поиска игроков недоступен.");
            return;
        }
        if (IPermissionService.get() == null) {
            sender.sendMessage("§cСервис прав не зарегистрирован.");
            return;
        }
        String filter = input == null || input.equalsIgnoreCase("all") ? "" : input.trim().toUpperCase(Locale.ROOT);
        boolean exact = false;
        if (filter.equals("HERE")) {
            RealmInfo current = IRealmService.get() == null ? null : IRealmService.get().getCurrentRealmInfo();
            if (current == null) {
                sender.sendMessage("§cНе удалось определить текущий реалм.");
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
        List<RealmId> searchedRealms = IRealmService.get().getRealms().stream()
                .map(RealmInfo::getRealmId)
                .filter(realm -> exactRealm
                        ? realm.getRealmName().equalsIgnoreCase(realmFilter)
                        : realm.getRealmName().toUpperCase(Locale.ROOT).startsWith(realmFilter))
                .distinct()
                .sorted(Comparator.comparing(RealmId::getTypeName).thenComparingInt(RealmId::getId))
                .toList();
        String search = realmFilter.isEmpty() ? "все реалмы"
                : exactRealm ? "реалм " + realmFilter : "префикс " + realmFilter + "*";
        sender.sendMessage("§7Поиск персонала: §f" + search + " §8| §7Реалмов: §f" + searchedRealms.size());
        if (searchedRealms.isEmpty()) {
            sender.sendMessage("§7Реалмы по этому фильтру не найдены.");
            return;
        }
        TextComponent scope = new TextComponent("§7Наведи, чтобы посмотреть список проверяемых реалмов.");
        scope.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(
                String.join("\n", searchedRealms.stream().map(RealmId::getRealmName).toList()))));
        sender.sendMessage(new BaseComponent[]{scope});
        try {
            loadPlayers(searchedRealms)
                    .orTimeout(3, TimeUnit.SECONDS)
                    .whenCompleteAsync((players, error) -> {
                        if (error != null) {
                            log.error("Failed to locate online players. filter={}", realmFilter, error);
                            sender.sendMessage("§cНе удалось получить игроков выбранных реалмов.");
                            return;
                        }
                        sender.sendMessage("§7Проверено реалмов: §f" + searchedRealms.size()
                                + " §8| §7Игроков: §f" + players.size());
                        listStaff(execution, realmFilter, exactRealm, players);
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to locate online players. filter={}", realmFilter, exception);
            sender.sendMessage("§cНе удалось запросить текущий онлайн сети.");
        }
    }

    private CompletableFuture<Map<UUID, RealmId>> loadPlayers(List<RealmId> realms) {
        List<CompletableFuture<Map<UUID, RealmId>>> requests = new ArrayList<>();

        for (RealmId realm : realms) {
            requests.add(ILocateService.get().getPlayersOnRealm(realm).thenApply(ids -> {
                Map<UUID, RealmId> players = new HashMap<>();
                for (UUID id : ids) {
                    players.put(id, realm);
                }
                return players;
            }));
        }

        return CompletableFuture.allOf(requests.toArray(new CompletableFuture<?>[0]))
                .thenApply(ignored -> {
                    Map<UUID, RealmId> players = new HashMap<>();
                    for (CompletableFuture<Map<UUID, RealmId>> request : requests) {
                        players.putAll(request.join());
                    }
                    return players;
                });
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
            sender.sendMessage("§7На подходящих реалмах никого нет.");
            return;
        }
        try {
            IPermissionService.get().getPermissionContextList(new ArrayList<>(locations.keySet()))
                    .orTimeout(3, TimeUnit.SECONDS)
                    .thenCompose(contexts -> {
                        List<CompletableFuture<StaffEntry>> requests = new ArrayList<>();
                        for (IPermissionContext context : contexts) {
                            if (context == null) continue;
                            IGroup staff = context.getStaffGroup();
                            LocationSnapshot location = locations.get(context.getId());
                            if (staff == null || !staff.isStaffGroup() || staff.isDefault() || location == null) continue;
                            String name = context.getRawUsername();
                            if (name == null || name.isBlank()) name = context.getId().toString();
                            String finalName = name;
                            String role = staff.getFullName();
                            if (role == null || role.isBlank()) role = staff.getName();
                            String finalRole = role;
                            Instant requestedAt = Instant.now();
                            requests.add(loadSession(context.getId(), location.realm(), requestedAt, 0, List.of())
                                    .completeOnTimeout(new Session(null, null), 2, TimeUnit.SECONDS)
                                    .exceptionally(error -> new Session(null, null))
                                    .thenApply(session -> new StaffEntry(context.getId(), finalName, finalRole, location,
                                            session.joined(), session.realmJoined())));
                        }
                        return CompletableFuture.allOf(requests.toArray(new CompletableFuture<?>[0]))
                                .thenApply(ignored -> requests.stream().map(CompletableFuture::join).toList());
                    })
                    .whenCompleteAsync((entries, error) -> {
                        if (error != null) {
                            log.error("Failed to list online staff", error);
                            sender.sendMessage("§cНе удалось получить список персонала.");
                            return;
                        }
                        Map<String, List<StaffEntry>> groups = new TreeMap<>();
                        for (StaffEntry entry : entries) {
                            groups.computeIfAbsent(entry.location().group(), ignored -> new ArrayList<>()).add(entry);
                        }
                        int count = groups.values().stream().mapToInt(List::size).sum();
                        sender.sendMessage("§6Персонал онлайн: §e" + count);
                        if (entries.isEmpty()) {
                            sender.sendMessage("§7Персонал на проверенных реалмах не найден.");
                            return;
                        }
                        sender.sendMessage("§7В сети: с последнего входа. На реалме: с последнего перехода.");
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
                                    sender.sendMessage("§7    • §f" + entry.name() + " §7(" + entry.role()
                                            + ") §8| §7в сети §a" + elapsed(entry.joined(), now)
                                            + " §8| §7на реалме §e" + elapsed(entry.realmJoined(), now));
                                }
                            }
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error("Failed to request online staff", exception);
            sender.sendMessage("§cНе удалось запросить список персонала.");
        }
    }

    private CompletableFuture<Session> loadSession(UUID id, RealmId realm, Instant now, int window,
                                                    List<PlayerTransition> recent) {
        if (Instant.now().isAfter(now.plusSeconds(2))) {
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
            if (joined != null || left || window == HISTORY_DAYS.length - 1 || Instant.now().isAfter(now.plusSeconds(2)))
                return CompletableFuture.completedFuture(new Session(joined, realmJoined));
            return loadSession(id, realm, now, window + 1, events);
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
                " §7— персонала: §f" + count)));
        return new BaseComponent[]{line};
    }

    private static String elapsed(Instant from, Instant to) {
        if (from == null) return "нет данных";
        long seconds = Math.max(0, Duration.between(from, to).getSeconds());
        return seconds / 3600 + " ч " + seconds % 3600 / 60 + " мин";
    }

    private record LocationSnapshot(RealmId realm, String group) {}
    private record StaffEntry(UUID id, String name, String role, LocationSnapshot location, Instant joined, Instant realmJoined) {}
    private record Session(Instant joined, Instant realmJoined) {}
}

package dev.jhonnik.newyear.patron;

import dev.jhonnik.newyear.patron.config.PatronConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public final class PatronService {
    private static final int MAX_REMEMBERED_ROLLS = 32;
    private static final long SESSION_DURATION_MILLIS = 30 * 60_000L;
    private static final double MAX_SESSION_DISTANCE_SQUARED = 64;

    private final ConfigSupplier<PatronConfig> config;
    private final MessageService messageService;
    private final StatService statService;

    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, String> statSignatures = new HashMap<>();
    private final Map<UUID, PodiumSnapshot> podiumSnapshots = new HashMap<>();
    private final Set<String> unavailablePodiums = new HashSet<>();

    public PatronService(ConfigSupplier<PatronConfig> config, MessageService messageService, StatService statService) {
        this.config = config;
        this.messageService = messageService;
        this.statService = statService;
        validateAndEnrich();
    }

    public void initialize(NewYearPlayer player) {
        if (player.getPatrons() == null) {
            player.setPatrons(new PatronState());
        }
        player.registerStatProvider(() -> getActiveStats(player));
    }

    public void reload() {
        validateAndEnrich();
        statSignatures.clear();
        podiumSnapshots.clear();
        unavailablePodiums.clear();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null || !player.isModsLoaded()) {
                continue;
            }
            PatronState state = player.getPatrons();
            state.setRevision(state.getRevision() + 1);
            player.invalidateStatCache();
        }
    }

    public void open(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline() || !player.isModsLoaded()) {
            return;
        }

        Session session = new Session(UUID.randomUUID(), bukkitPlayer.getLocation().clone(), System.currentTimeMillis() + SESSION_DURATION_MILLIS);
        sessions.put(player.getId(), session);
        sendState(player, session, null, null, null, true);
    }

    public void handle(NewYearPlayer player, PatronPayload.Request request) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline() || !player.isModsLoaded() || request == null || request.getRequestId() == null || request.getAction() == null) {
            return;
        }

        if (request.getAction() == PatronPayload.Action.OPEN_PODIUM) {
            openPodium(player, request);
            return;
        }

        Session session = sessions.get(player.getId());
        PatronState.Roll result = null;
        String error = null;

        try {
            require(session != null && session.id().equals(request.getSessionId()), "Откройте меню через NPC.");
            require(System.currentTimeMillis() <= session.expiresAt(), "Откройте меню через NPC повторно.");

            Location currentLocation = bukkitPlayer.getLocation();
            require(currentLocation.getWorld().equals(session.anchor().getWorld()) && currentLocation.distanceSquared(session.anchor()) <= MAX_SESSION_DISTANCE_SQUARED, "Вы отошли слишком далеко от NPC.");

            PatronState state = player.getPatrons();

            if (request.getAction() == PatronPayload.Action.ROLL && state.getRolls().containsKey(request.getRequestId())) {
                result = state.getRolls().get(request.getRequestId());
            } else if (request.getAction() != PatronPayload.Action.REFRESH) {
                require(request.getRevision() == state.getRevision(), "Состояние изменилось. Повторите действие.");
                require(System.currentTimeMillis() >= state.getRollingUntil(), "Дождитесь окончания прокрутки.");

                switch (request.getAction()) {
                    case ROLL -> result = roll(player, request.getRequestId());
                    case EQUIP -> equip(player, request.getSlot(), request.getPatronId());
                    case UNEQUIP -> unequip(player, request.getSlot());
                    default -> {
                    }
                }
            }
        } catch (MenuException exception) {
            error = exception.getMessage();
        }

        sendState(player, session, request, result, error, false);
    }

    private void openPodium(NewYearPlayer player, PatronPayload.Request request) {
        Session session = sessions.get(player.getId());

        try {
            Player bukkitPlayer = player.getPlayer();
            var simulatorWorld = player.getCurrentWorld();

            require(
                    simulatorWorld != null,
                    "Локация ещё не загружена."
            );

            require(
                    System.currentTimeMillis() >= player.getPatrons().getRollingUntil(),
                    "Дождитесь окончания призыва."
            );

            require(
                    request.getSlot() >= 0 && request.getSlot() <= 2,
                    "Слот не найден."
            );

            PatronConfig.Podium podium = config.get()
                    .getPodiums()
                    .stream()
                    .filter(value ->
                            simulatorWorld.getId().equals(value.getWorldId()) && value.getSlot() == request.getSlot()
                    )
                    .findFirst()
                    .orElseThrow(() -> new MenuException("Подиум не найден."));

            Location location = SimulatorWorldService.requireLocation(
                    List.of(simulatorWorld.getMap()),
                    podium.getPoint()
            );

            Location current = bukkitPlayer.getLocation();

            require(
                    current.getWorld().equals(location.getWorld()) && current.distanceSquared(location) <= 36,
                    "Подойдите ближе к покровителю."
            );

            session = new Session(
                    UUID.randomUUID(),
                    location.clone(),
                    System.currentTimeMillis() + SESSION_DURATION_MILLIS
            );

            sessions.put(player.getId(), session);

            sendState(
                    player,
                    session,
                    request,
                    null,
                    null,
                    true
            );
        } catch (MenuException exception) {
            sendState(
                    player,
                    session,
                    request,
                    null,
                    exception.getMessage(),
                    false
            );
        } catch (IllegalStateException exception) {
            log.warn(
                    "Failed to resolve patron podium. playerId={}, slot={}",
                    player.getId(),
                    request.getSlot(),
                    exception
            );

            sendState(
                    player,
                    session,
                    request,
                    null,
                    "Подиум временно недоступен.",
                    false
            );
        }
    }

    private ModelDisplay createEmptyPodiumDisplay(int slot) {
        if (slot < 0 || slot > 2) {
            throw new IllegalArgumentException("Unknown patron slot: " + slot);
        }

        ModelDisplay display = new ModelDisplay();
        display.setPath("bedrock/npcs/npc_alex_poses.model");
        display.setTexturePath("texture");
        display.setAnimation("black.pose1");
        display.setScale(1);
        display.setBaseSize(32);

        return display;
    }

    public void grantKeys(NewYearPlayer player, long amount) {
        require(amount > 0, "Количество ключей должно быть положительным.");
        PatronState state = player.getPatrons();
        state.setKeys(Math.addExact(state.getKeys(), amount));
        state.setRevision(state.getRevision() + 1);
    }

    public void unlockQuestSlot(NewYearPlayer player) {
        PatronState state = player.getPatrons();
        if (state.isQuestSlotUnlocked()) {
            return;
        }
        state.setQuestSlotUnlocked(true);
        state.setRevision(state.getRevision() + 1);
        player.invalidateStatCache();
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null || !player.isModsLoaded()) {
                podiumSnapshots.remove(bukkitPlayer.getUniqueId());
                continue;
            }

            String signature = getUnlockedSlots(player) + ":" + player.getPatrons().getEquipped();
            String previousSignature = statSignatures.put(player.getId(), signature);

            if (!Objects.equals(previousSignature, signature)) {
                player.invalidateStatCache();
            }

            sendPodiums(player);
        }
    }

    public String getDonateSlotProduct() {
        return config.get().getDonateSlotProduct();
    }

    public void onDonateSlotPurchased(NewYearPlayer player) {
        PatronState state = player.getPatrons();
        state.setRevision(state.getRevision() + 1);
        player.invalidateStatCache();
    }

    public void destroy(UUID playerId) {
        sessions.remove(playerId);
        statSignatures.remove(playerId);
        podiumSnapshots.remove(playerId);
    }

    private void validateAndEnrich() {
        PatronConfig current = config.get();
        double totalWeight = 0;

        for (var entry : current.getPatrons().entrySet()) {
            String id = entry.getKey();
            PatronConfig.Definition definition = entry.getValue();

            if (id == null || id.isBlank() || definition == null || definition.getDisplay() == null || !definition.getDisplay().isValid() || !Double.isFinite(definition.getWeight()) || definition.getWeight() <= 0 || !Double.isFinite(definition.getDisplay().getBaseSize()) || definition.getDisplay().getBaseSize() <= 0 || !Float.isFinite(definition.getDisplay().getScale()) || definition.getDisplay().getScale() <= 0) {
                throw new IllegalStateException("Invalid patron definition: " + id);
            }

            for (Stat stat : definition.getStats()) {
                Stat expected = statService.requireStatDefinition(stat.getName()).createStat();
                if (!expected.canMerge(stat) || !Double.isFinite(stat.getValue())) {
                    throw new IllegalStateException("Invalid patron stat. patronId=" + id + ", statName=" + stat.getName());
                }
                statService.enrich(stat);
            }

            totalWeight += definition.getWeight();
        }

        if (!Double.isFinite(totalWeight) || totalWeight <= 0) {
            throw new IllegalStateException("Invalid total patron weight");
        }

        Set<String> occupiedSlots = new HashSet<>();
        Set<String> occupiedPoints = new HashSet<>();

        for (PatronConfig.Podium podium : current.getPodiums()) {
            String slotKey = podium.getWorldId() + ":" + podium.getSlot();
            String pointKey = podium.getWorldId() + ":" + podium.getPoint();

            if (!occupiedSlots.add(slotKey)) {
                throw new IllegalStateException("Duplicate patron podium slot: " + slotKey);
            }
            if (!occupiedPoints.add(pointKey)) {
                throw new IllegalStateException("Duplicate patron podium point: " + pointKey);
            }
        }
    }

    private Set<Integer> getUnlockedSlots(NewYearPlayer player) {
        Set<Integer> slots = new LinkedHashSet<>();
        slots.add(0);

        if (!config.get().isSecondSlotRequiresQuest() || player.getPatrons().isQuestSlotUnlocked()) {
            slots.add(1);
        }

        int purchased = player.getPurchasedDonate().getOrDefault(config.get().getDonateSlotProduct(), 0);
        if (purchased > 0) {
            slots.add(2);
        }

        return slots;
    }

    private Collection<Stat> getActiveStats(NewYearPlayer player) {
        Map<String, Stat> stats = new LinkedHashMap<>();
        Set<String> processedPatrons = new HashSet<>();

        Set<Integer> unlockedSlots = getUnlockedSlots(player);
        PatronState state = player.getPatrons();

        for (var entry : state.getEquipped().entrySet()) {
            String patronId = entry.getValue();

            if (!unlockedSlots.contains(entry.getKey()) || !state.getOwned().contains(patronId) || !processedPatrons.add(patronId)) {
                continue;
            }

            PatronConfig.Definition definition = config.get().getPatrons().get(patronId);
            if (definition == null) {
                continue;
            }

            for (Stat source : definition.getStats()) {
                String key = source.getClass().getName() + ":" + source.getName();
                Stat existing = stats.get(key);

                if (existing == null) {
                    stats.put(key, source.copy());
                } else {
                    existing.merge(source);
                }
            }
        }

        return new ArrayList<>(stats.values());
    }

    private PatronState.Roll roll(NewYearPlayer player, UUID requestId) {
        PatronState state = player.getPatrons();
        PatronConfig current = config.get();

        require(state.getKeys() > 0, "Нет ключей покровителей.");

        String winnerId = new WeightedRandomPicker<>(current.getPatrons().keySet(), id -> current.getPatrons().get(id).getWeight()).pick();
        boolean duplicate = state.getOwned().contains(winnerId);

        int fragments = state.getFragments();
        long createdKeys = 0;

        if (duplicate) {
            fragments = Math.addExact(fragments, 1);
            createdKeys = fragments / current.getFragmentsPerKey();
            fragments %= current.getFragmentsPerKey();
        }

        long remainingKeys = Math.addExact(state.getKeys() - 1, createdKeys);
        long endsAt = Math.addExact(System.currentTimeMillis(), current.getRollMillis());

        PatronState.Roll result = new PatronState.Roll();
        result.setPatronId(winnerId);
        result.setDuplicate(duplicate);
        result.setCreatedKeys(createdKeys);
        result.setEndsAt(endsAt);

        state.setKeys(remainingKeys);
        state.setFragments(fragments);
        state.getOwned().add(winnerId);
        state.setRollingUntil(endsAt);
        state.setRevision(state.getRevision() + 1);
        state.getRolls().put(requestId, result);

        while (state.getRolls().size() > MAX_REMEMBERED_ROLLS) {
            UUID oldestRequestId = state.getRolls().keySet().iterator().next();
            state.getRolls().remove(oldestRequestId);
        }

        log.info("Patron rolled. playerId={}, patronId={}, duplicate={}, createdKeys={}", player.getId(), winnerId, duplicate, createdKeys);
        return result;
    }

    private void equip(NewYearPlayer player, int slot, String patronId) {
        PatronState state = player.getPatrons();

        require(getUnlockedSlots(player).contains(slot), "Слот недоступен.");
        require(patronId != null && config.get().getPatrons().containsKey(patronId), "Покровитель не найден.");
        require(state.getOwned().contains(patronId), "Этот покровитель ещё не открыт.");

        for (var entry : state.getEquipped().entrySet()) {
            require(entry.getKey() == slot || !Objects.equals(entry.getValue(), patronId), "Этот покровитель уже установлен в другом слоте.");
        }

        state.getEquipped().put(slot, patronId);
        state.setRevision(state.getRevision() + 1);
        player.invalidateStatCache();
    }

    private void unequip(NewYearPlayer player, int slot) {
        require(getUnlockedSlots(player).contains(slot), "Слот недоступен.");
        PatronState state = player.getPatrons();
        state.getEquipped().remove(slot);
        state.setRevision(state.getRevision() + 1);
        player.invalidateStatCache();
    }

    private void sendState(
            NewYearPlayer player,
            Session session,
            PatronPayload.Request request,
            PatronState.Roll roll,
            String error,
            boolean openMenu
    ) {
        PatronState state = player.getPatrons();
        PatronConfig current = config.get();

        PatronPayload.State response = new PatronPayload.State();
        response.setRequestId(request == null ? null : request.getRequestId());
        response.setSessionId(session == null ? null : session.id());
        response.setOpenMenu(openMenu);
        if (openMenu && request != null && request.getAction() == PatronPayload.Action.OPEN_PODIUM) {
            response.setPreviewId(responseSlotPatron(player, request.getSlot()));
            response.setSelectedSlot(request.getSlot());
        }
        response.setError(error);
        response.setRevision(state.getRevision());
        response.setKeys(state.getKeys());
        response.setFragments(state.getFragments());
        response.setFragmentsPerKey(current.getFragmentsPerKey());
        response.setOwned(new HashSet<>(state.getOwned()));
        response.setEquipped(new LinkedHashMap<>(state.getEquipped()));
        response.setUnlockedSlots(getUnlockedSlots(player));
        response.setActiveStats(getActiveStats(player).stream().map(Stat::getWithName).collect(Collectors.toList()));

        double totalWeight = current.getPatrons().values().stream().mapToDouble(PatronConfig.Definition::getWeight).sum();

        for (var entry : current.getPatrons().entrySet()) {
            PatronConfig.Definition definition = entry.getValue();
            PatronPayload.Patron view = new PatronPayload.Patron();
            view.setId(entry.getKey());
            view.setDisplayName(definition.getDisplayName());
            view.setRarity(definition.getRarity().getColoredDisplayName());
            view.setChance(definition.getWeight() / totalWeight * 100);
            view.setDisplay(definition.getDisplay().copy());
            view.setStats(definition.getStats().stream().map(Stat::getWithName).collect(Collectors.toList()));
            response.getPatrons().add(view);
        }

        if (roll != null) {
            response.setWinnerId(roll.getPatronId());
            response.setDuplicate(roll.isDuplicate());
            response.setCreatedKeys(roll.getCreatedKeys());
            response.setRollMillis(Math.max(0, roll.getEndsAt() - System.currentTimeMillis()));
        }

        messageService.send(player.getPlayer(), PatronPayload.STATE_CHANNEL, response);
    }

    private String responseSlotPatron(NewYearPlayer player, int slot) {
        if (!getUnlockedSlots(player).contains(slot)) {
            return null;
        }

        String patronId = player.getPatrons().getEquipped().get(slot);

        if (patronId == null
                || !player.getPatrons().getOwned().contains(patronId)
                || !config.get().getPatrons().containsKey(patronId)) {
            return null;
        }

        return patronId;
    }

    private void sendPodiums(NewYearPlayer player) {
        PatronPayload.Podiums payload = new PatronPayload.Podiums();
        var simulatorWorld = player.getCurrentWorld();

        if (simulatorWorld != null) {
            PatronConfig current = config.get();
            payload.setEmptyDisplays(Collections.emptyList());

            String worldId = simulatorWorld.getId();
            Set<Integer> unlockedSlots = getUnlockedSlots(player);
            PatronState state = player.getPatrons();

            for (PatronConfig.Podium podium : current.getPodiums()) {
                if (!worldId.equals(podium.getWorldId())) {
                    continue;
                }

                boolean unlocked = unlockedSlots.contains(podium.getSlot());

                String patronId = unlocked ? state.getEquipped().get(podium.getSlot()) : null;

                PatronConfig.Definition definition =
                        patronId != null && state.getOwned().contains(patronId)
                                ? current.getPatrons().get(patronId)
                                : null;

                boolean empty = definition == null;

                String pointKey = worldId + ":" + podium.getPoint();
                Location location;

                try {
                    location = SimulatorWorldService.requireLocation(
                            List.of(simulatorWorld.getMap()),
                            podium.getPoint()
                    );
                    unavailablePodiums.remove(pointKey);
                } catch (IllegalStateException exception) {
                    if (unavailablePodiums.add(pointKey)) {
                        log.warn(
                                "Patron podium point unavailable. worldId={}, point={}",
                                worldId,
                                podium.getPoint(),
                                exception
                        );
                    }
                    continue;
                }

                PatronPayload.Podium view = new PatronPayload.Podium();
                view.setSlot(podium.getSlot());
                view.setEmpty(empty);
                view.setUnlocked(unlocked);

                if (!empty) {
                    view.setPatronId(patronId);
                    view.setDisplayName(definition.getDisplayName());
                    view.setRarity(
                            definition.getRarity().getColoredDisplayName()
                    );
                    view.setStats(
                            definition.getStats()
                                    .stream()
                                    .map(Stat::getWithName)
                                    .collect(Collectors.toList())
                    );
                }

                view.setDisplay(empty ? createEmptyPodiumDisplay(podium.getSlot()) : definition.getDisplay().copy());
                view.setX(location.getX());
                view.setY(location.getY());
                view.setZ(location.getZ());
                view.setYaw(location.getYaw());

                payload.getPodiums().add(view);
            }
        }

        Player viewer = player.getPlayer();
        PodiumSnapshot snapshot = new PodiumSnapshot(viewer, viewer.getWorld(), payload);
        if (snapshot.equals(podiumSnapshots.get(player.getId()))) return;

        messageService.send(
                player.getPlayer(),
                PatronPayload.PODIUM_CHANNEL,
                payload
        );
        podiumSnapshots.put(player.getId(), snapshot);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new MenuException(message);
        }
    }

    private record PodiumSnapshot(Player viewer, org.bukkit.World world, PatronPayload.Podiums payload) {
    }

    private record Session(UUID id, Location anchor, long expiresAt) {
    }
}

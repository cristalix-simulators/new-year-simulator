package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class ToyMachineService
        implements PayloadListener<ToyMachineMenuPayload.Request> {

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<ToyMachineConfig> config;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final VisualObjectService visualObjectService;
    private final MessageService messages;

    private final Map<UUID, ToyMachine> machinesById = new HashMap<>();
    private final Map<UUID, Session> sessions = new HashMap<>();

    private long previousTick = System.nanoTime();

    public ToyMachineService(
            SimulatorWorldService worldService,
            ConfigSupplier<ToyMachineConfig> config,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            VisualObjectService visualObjectService,
            MessageService messages
    ) {
        this.worldService = worldService;
        this.config = config;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.visualObjectService = visualObjectService;
        this.messages = messages;
    }

    public void register() {
        List<ToyMachineVisualObject> visuals = new ArrayList<>();

        for (ToyMachineDefinition definition
                : config.get().getToyMachines()) {
            ToyMachineVisualObject visual = new ToyMachineVisualObject(
                    worldService.requireLocation(definition.getPoint()),
                    definition
            );

            machinesById.put(
                    visual.getId(),
                    new ToyMachine(definition, visual)
            );

            visuals.add(visual);
        }

        visualObjectService.addVisualObjects(visuals);
    }

    public void open(NewYearPlayer player, UUID machineId) {
        ToyMachine machine = machinesById.get(machineId);

        if (machine == null || !isNear(player, machine)) {
            return;
        }

        try {
            requireAccess(player, machine);

            Session session = new Session(machine);
            ensureBoard(player, session);

            sessions.put(player.getId(), session);

            messages.send(
                    player.getPlayer(),
                    ToyMachineMenuPayload.OPEN,
                    view(player, session, null)
            );
        } catch (IllegalStateException exception) {
            NotificationService.fail(player, exception.getMessage());
        }
    }

    @Override
    public @NonNull String getChannel() {
        return ToyMachineMenuPayload.ACTION;
    }

    @Override
    public void onMessage(
            @NonNull Player bukkitPlayer,
            ToyMachineMenuPayload.@NonNull Request input
    ) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null
                || !bukkitPlayer.isOnline()
                || input.getRequestId() == null
                || input.getAction() == null) {
            return;
        }

        Session session = sessions.get(player.getId());

        if (session == null
                || !session.id.equals(input.getSessionId())) {
            return;
        }

        ToyMachineMenuPayload.View receipt =
                session.receipts.get(input.getRequestId());

        if (receipt != null) {
            messages.send(
                    bukkitPlayer,
                    ToyMachineMenuPayload.UPDATE,
                    receipt
            );
            return;
        }

        if (input.getAction() == ToyMachineMenuPayload.Action.CLOSE) {
            sessions.remove(player.getId());
            return;
        }

        ToyMachineMenuPayload.View response;

        try {
            if (!isNear(player, session.machine)) {
                throw new IllegalStateException(
                        "Подойдите к автомату ближе"
                );
            }

            requireAccess(player, session.machine);

            if (System.currentTimeMillis() < session.availableAt) {
                throw new IllegalStateException(
                        "Дождитесь выдачи игрушек"
                );
            }

            List<Toy> results = Collections.emptyList();

            switch (input.getAction()) {
                case BUY_TOKEN -> buyTokens(player, session, input);
                case CLAIM_FREE_TOKEN -> claimFree(player, session);
                case TAKE -> results = take(player, session, input);
                default -> throw new IllegalArgumentException(
                        "Неизвестное действие"
                );
            }

            response = view(player, session, input.getRequestId());

            if (!results.isEmpty()) {
                response.setResults(results);
                response.setClaimedSlots(
                        new ArrayList<>(input.getSlots())
                );
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            response = view(player, session, input.getRequestId());
            response.setError(exception.getMessage());
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to process toy machine request. " + "playerId={}, requestId={}, action={}",
                    player.getId(),
                    input.getRequestId(),
                    input.getAction(),
                    exception
            );

            response = view(player, session, input.getRequestId());
            response.setError(
                    "Не удалось выполнить действие. Попробуйте ещё раз."
            );
        }

        session.receipts.put(input.getRequestId(), response);

        if (session.receipts.size() > 64) {
            session.receipts.remove(
                    session.receipts.keySet().iterator().next()
            );
        }

        messages.send(
                bukkitPlayer,
                ToyMachineMenuPayload.UPDATE,
                response
        );
    }

    private void buyTokens(
            NewYearPlayer player,
            Session session,
            ToyMachineMenuPayload.Request input
    ) {
        ToyMachinePlayerState state = state(player);

        int level = session.machine.definition().getLevel();
        int paid = state.getPaidTokensByLevel().getOrDefault(level, 0);
        int amount = input.getAmount();

        if (amount < 1 || (long) paid + amount > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Укажите корректное количество жетонов"
            );
        }

        BigNumber price = config.get().tokenPrice(level);

        if (input.getUnitPrice() == null
                || price.compareTo(input.getUnitPrice()) != 0) {
            throw new IllegalStateException(
                    "Цена изменилась. Подтвердите покупку заново"
            );
        }

        BigNumber total = price.multiply(amount);

        if (player.requireResource("money").getValue().lessThan(total)) {
            throw new IllegalStateException(
                    "Недостаточно денег для покупки жетонов"
            );
        }

        player.subtractResource("money", total);
        state.getPaidTokensByLevel().put(level, paid + amount);
    }

    private List<Toy> take(
            NewYearPlayer player,
            Session session,
            ToyMachineMenuPayload.Request input
    ) {
        int amount = input.getAmount();
        List<Integer> selected = input.getSlots();

        if (amount != 1 && amount != 3 && amount != 5) {
            throw new IllegalArgumentException(
                    "Можно получить 1, 3 или 5 игрушек"
            );
        }

        if (selected == null
                || selected.size() != amount
                || selected.stream().anyMatch(index -> index == null)
                || new HashSet<>(selected).size() != amount) {
            throw new IllegalArgumentException(
                    "Выберите нужное количество разных ячеек"
            );
        }

        List<String> board = ensureBoard(player, session);

        if (input.getRevision() != session.revision) {
            throw new IllegalStateException(
                    "Содержимое автомата изменилось. Выберите игрушки заново"
            );
        }

        for (int index : selected) {
            if (index < 0 || index >= board.size()) {
                throw new IllegalArgumentException(
                        "Одна из выбранных игрушек недоступна"
                );
            }
        }

        ToyMachinePlayerState state = state(player);
        int level = session.machine.definition().getLevel();
        int paid = state.getPaidTokensByLevel().getOrDefault(level, 0);

        if ((long) state.getFreeTokens() + paid < amount) {
            throw new IllegalStateException(
                    "Недостаточно жетонов для получения " + amount + " игрушек"
            );
        }

        List<ToyDefinition> pool = definitions(session);
        Map<String, ToyDefinition> definitionsByName = new HashMap<>();

        for (ToyDefinition definition : pool) {
            definitionsByName.put(definition.getName(), definition);
        }

        List<Toy> results = new ArrayList<>(amount);
        List<String> replacements = new ArrayList<>(amount);

        for (int index : selected) {
            ToyDefinition definition =
                    definitionsByName.get(board.get(index));

            if (definition == null) {
                throw new IllegalStateException(
                        "Эта игрушка больше недоступна"
                );
            }

            Toy toy = gameObjectService.create(definition, player);
            toy.setLevel(level);

            results.add(toy);
            replacements.add(randomDefinition(pool).getName());
        }

        var inventory = player.getInventory();

        long limitedCount = results.stream()
                .filter(toy -> !inventory.getUnlimitedItems()
                        .contains(toy.getName()))
                .count();

        long existing = inventory.countItem(Toy.SECTION, Toy.TYPE);
        long limit = inventory.getLimit(Toy.TYPE);

        if (limitedCount > 0 && existing + limitedCount > limit) {
            long missing = existing + limitedCount - limit;

            throw new IllegalStateException(
                    "Освободите место в инвентаре игрушек. " + "Не хватает ячеек: " + missing
            );
        }

        List<Toy> granted = new ArrayList<>(amount);

        try {
            for (Toy toy : results) {
                if (!playerService.addItem(player, toy)) {
                    throw new IllegalStateException(
                            "Не удалось выдать всю пачку игрушек"
                    );
                }

                granted.add(toy);
            }
        } catch (RuntimeException exception) {
            for (Toy toy : granted) {
                playerService.takeItem(player, toy);
            }

            throw exception;
        }

        int freeUsed = Math.min(state.getFreeTokens(), amount);
        int paidUsed = amount - freeUsed;

        state.setFreeTokens(state.getFreeTokens() - freeUsed);

        if (paidUsed > 0) {
            state.getPaidTokensByLevel().put(level, paid - paidUsed);
        }

        for (int i = 0; i < selected.size(); i++) {
            board.set(selected.get(i), replacements.get(i));
        }

        session.revision++;
        session.availableAt =
                System.currentTimeMillis() + animationMillis();

        return results;
    }

    private long animationMillis() {

        return Math.max(
                1000,
                Math.min(
                        1800,
                        config.get().getAnimationDuration().toMillis()
                )
        );
    }

    private ToyMachinePlayerState state(NewYearPlayer player) {
        ToyMachinePlayerState state = player.getToyMachineState();

        if (state == null) {
            state = new ToyMachinePlayerState();
            player.setToyMachineState(state);
        }

        if (state.getFreeByMachine() == null) {
            state.setFreeByMachine(new HashMap<>());
        }

        if (!state.isSharedFreeTokensInitialized()) {
            long total = Math.max(0, state.getFreeTokens());

            if (state.getFreeTokens() < 0
                    && state.getFreeByMachine().isEmpty()) {
                total = config.get().getInitialFreeTokens();
            }

            for (ToyMachinePlayerState.FreeTokens free
                    : state.getFreeByMachine().values()) {
                total += Math.max(0, free.getTokens());
                free.setTokens(0);
            }

            state.setFreeTokens(
                    (int) Math.min(Integer.MAX_VALUE, total)
            );

            state.setSharedFreeTokensInitialized(true);
        }

        if (state.getPaidTokensByLevel() == null) {
            state.setPaidTokensByLevel(new HashMap<>());
        }

        if (state.getPaidTokens() > 0) {
            state.getPaidTokensByLevel().merge(
                    1,
                    state.getPaidTokens(),
                    (left, right) -> (int) Math.min(
                            Integer.MAX_VALUE,
                            (long) left + right
                    )
            );

            state.setPaidTokens(0);
        }

        if (state.getBoards() == null) {
            state.setBoards(new HashMap<>());
        }

        return state;
    }

    private ToyMachinePlayerState.FreeTokens freeState(
            ToyMachinePlayerState state,
            ToyMachineDefinition machine
    ) {
        ToyMachinePlayerState.FreeTokens free =
                state.getFreeByMachine().get(machine.getName());

        if (free == null) {
            free = new ToyMachinePlayerState.FreeTokens();

            if (state.getFreeProgressMillis() > 0) {
                free.setProgressMillis(state.getFreeProgressMillis());
                state.setFreeProgressMillis(0);
            }

            state.getFreeByMachine().put(machine.getName(), free);
        }

        free.setProgressMillis(
                Math.max(
                        0,
                        Math.min(
                                config.get().freeTokenInterval(machine),
                                free.getProgressMillis()
                        )
                )
        );

        return free;
    }

    private void claimFree(
            NewYearPlayer player,
            Session session
    ) {
        ToyMachinePlayerState state = state(player);

        ToyMachinePlayerState.FreeTokens free = freeState(
                state,
                session.machine.definition()
        );

        if (state.getFreeTokens() == Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "Не удалось зачислить жетон"
            );
        }

        if (free.getProgressMillis() < config.get().freeTokenInterval(
                session.machine.definition()
        )) {
            throw new IllegalStateException(
                    "Бесплатный жетон ещё не готов"
            );
        }

        state.setFreeTokens(state.getFreeTokens() + 1);
        free.setProgressMillis(0);
    }

    private List<ToyDefinition> definitions(Session session) {
        String worldId = worldService.requireWorld(
                session.machine.visual().getLocation().getWorld()
        ).getId();

        return gameObjectService
                .getAllDefinitions(ToyDefinition.class)
                .stream()
                .filter(definition ->
                        worldId.equals(definition.getWorldId()))
                .toList();
    }

    private ToyDefinition randomDefinition(List<ToyDefinition> pool) {
        return pool.get(
                ThreadLocalRandom.current().nextInt(pool.size())
        );
    }

    private List<String> ensureBoard(
            NewYearPlayer player,
            Session session
    ) {
        List<ToyDefinition> pool = definitions(session);

        if (pool.isEmpty()) {
            throw new IllegalStateException(
                    "В этой локации нет доступных игрушек"
            );
        }

        List<String> board = state(player)
                .getBoards()
                .computeIfAbsent(
                        session.machine.definition().getName(),
                        ignored -> new ArrayList<>()
                );

        Set<String> valid = new HashSet<>();

        for (ToyDefinition definition : pool) {
            valid.add(definition.getName());
        }

        boolean changed = false;
        int displayed = config.get().getDisplayedToys();

        while (board.size() > displayed) {
            board.remove(board.size() - 1);
            changed = true;
        }

        for (int i = 0; i < board.size(); i++) {
            if (!valid.contains(board.get(i))) {
                board.set(i, randomDefinition(pool).getName());
                changed = true;
            }
        }

        while (board.size() < displayed) {
            board.add(randomDefinition(pool).getName());
            changed = true;
        }

        if (changed) {
            session.revision++;
        }

        return board;
    }

    private ToyMachineMenuPayload.View view(
            NewYearPlayer player,
            Session session,
            UUID requestId
    ) {
        ToyMachineMenuPayload.View view =
                new ToyMachineMenuPayload.View();

        view.setSessionId(session.id);
        view.setRequestId(requestId);
        view.setTitle(
                session.machine.definition().getDisplayName()
        );

        List<ToyDefinition> pool = definitions(session);

        List<String> board = pool.isEmpty()
                ? Collections.emptyList()
                : ensureBoard(player, session);

        if (pool.isEmpty()) {
            view.setError(
                    "В этой локации нет доступных игрушек"
            );
        }

        Map<String, ToyDefinition> definitionsByName = new HashMap<>();

        for (ToyDefinition definition : pool) {
            definitionsByName.put(definition.getName(), definition);
        }

        for (int i = 0; i < board.size(); i++) {
            String name = board.get(i);
            ToyDefinition definition = definitionsByName.get(name);

            if (definition == null) {
                continue;
            }

            ToyMachineMenuPayload.Slot slot =
                    new ToyMachineMenuPayload.Slot();

            slot.setIndex(i);
            slot.setName(name);
            slot.setDisplayName(definition.getDisplayName());
            slot.setDisplay(definition.getModelDisplay());

            view.getSlots().add(slot);
        }

        view.setRevision(session.revision);

        ToyMachinePlayerState state = state(player);
        ToyMachinePlayerState.FreeTokens free = freeState(
                state,
                session.machine.definition()
        );

        int level = session.machine.definition().getLevel();

        view.setLevel(level);
        view.setFreeTokens(state.getFreeTokens());
        view.setPaidTokens(
                state.getPaidTokensByLevel().getOrDefault(level, 0)
        );

        long remaining = Math.max(
                0,
                config.get().freeTokenInterval(
                        session.machine.definition()
                ) - free.getProgressMillis()
        );

        view.setFreeRemainingMillis(remaining);
        view.setFreeTokenReady(remaining == 0);

        view.setMoney(
                player.requireResource("money").getValue()
        );

        view.setTokenPrice(config.get().tokenPrice(level));
        view.setAnimationMillis(animationMillis());

        view.setBusyRemainingMillis(
                Math.max(
                        0,
                        session.availableAt - System.currentTimeMillis()
                )
        );

        return view;
    }

    public void tick() {
        long now = System.nanoTime();
        long dt = Math.max(0, (now - previousTick) / 1_000_000);

        previousTick = now;

        sessions.entrySet().removeIf(entry ->
                Bukkit.getPlayer(entry.getKey()) == null
        );

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null || !player.isModsLoaded()) {
                continue;
            }

            ToyMachinePlayerState state = state(player);

            for (ToyMachineDefinition machine
                    : config.get().getToyMachines()) {
                String perk = machine.getDonateProductId();

                if (perk != null
                        && !perk.isBlank()
                        && !player.hasPerk(perk)) {
                    continue;
                }

                ToyMachinePlayerState.FreeTokens free =
                        freeState(state, machine);

                free.setProgressMillis(
                        Math.min(
                                config.get().freeTokenInterval(machine),
                                free.getProgressMillis() + dt
                        )
                );
            }

            Session session = sessions.get(player.getId());

            if (session != null && isNear(player, session.machine)) {
                messages.send(
                        bukkitPlayer,
                        ToyMachineMenuPayload.UPDATE,
                        view(player, session, null)
                );
            }
        }
    }

    private void requireAccess(
            NewYearPlayer player,
            ToyMachine machine
    ) {
        String perk = machine.definition().getDonateProductId();

        if (perk != null
                && !perk.isBlank()
                && !player.hasPerk(perk)) {
            throw new IllegalStateException(
                    "Сначала купите доступ к этому автомату"
            );
        }
    }

    private boolean isNear(
            NewYearPlayer player,
            ToyMachine machine
    ) {
        Player bukkit = player.getPlayer();

        if (bukkit == null || !bukkit.isOnline()) {
            return false;
        }

        Location target = machine.visual().getLocation();
        Location location = bukkit.getLocation();

        return target.getWorld() != null
                && target.getWorld().equals(location.getWorld())
                && target.distanceSquared(location) <= 16;
    }

    public void refreshViews(NewYearPlayer player) {
        for (ToyMachine machine : machinesById.values()) {
            visualObjectService.updateViewers(
                    player,
                    machine.visual()
            );
        }
    }

    public void destroy() {
        visualObjectService.removeVisualObjects(
                machinesById.values()
                        .stream()
                        .map(ToyMachine::visual)
                        .toList()
        );

        machinesById.clear();
        sessions.clear();
    }

    private static final class Session {

        private final UUID id = UUID.randomUUID();
        private final ToyMachine machine;

        private final Map<UUID, ToyMachineMenuPayload.View> receipts =
                new LinkedHashMap<>();

        private int revision;
        private long availableAt;

        private Session(ToyMachine machine) {
            this.machine = machine;
        }
    }
}

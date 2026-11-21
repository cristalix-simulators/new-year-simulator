package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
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
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.guide.FirstGiftGuide;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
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
            requirePool(session);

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
                        NewYearI18n.TOY_TOY_MACHINE_SERVICE_COME_CLOSER
                );
            }

            requireAccess(player, session.machine);

            if (System.currentTimeMillis() < session.availableAt) {
                throw new IllegalStateException(
                        NewYearI18n.TOY_TOY_MACHINE_SERVICE_WAIT_DISPENSE
                );
            }

            if (input.getAction() == ToyMachineMenuPayload.Action.SET_BANNED) {
                setBanned(player, session, input);
                response = view(player, session, input.getRequestId());
            } else {
                DispenseResult result = take(player, session, input);
                response = view(player, session, input.getRequestId());
                response.setResults(result.rolled());
                response.setSkippedCount(result.rolled().size() - result.granted().size());
                response.setClaimedSlots(claimedSlots(session, result.rolled()));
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
                    NewYearI18n.TOY_TOY_MACHINE_SERVICE_ACTION_FAILED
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

    private DispenseResult take(
            NewYearPlayer player,
            Session session,
            ToyMachineMenuPayload.Request input
    ) {
        boolean freeSpin = input.getAction() == ToyMachineMenuPayload.Action.FREE_SPIN;
        int amount = freeSpin ? 1 : input.getAmount();

        if (freeSpin && freeSpinRemaining(player) > 0) {
            throw new IllegalStateException(NewYearI18n.TOY_TOY_MACHINE_SERVICE_FREE_SPIN_UNAVAILABLE);
        }

        if (amount < 1) {
            throw new IllegalArgumentException(
                    NewYearI18n.TOY_TOY_MACHINE_SERVICE_INVALID_AMOUNT
            );
        }

        List<ToyDefinition> pool = requirePool(session);

        int level = session.machine.definition().getLevel();
        boolean guidePurchase = FirstGiftGuide.isStage(player, "toy-machines");
        if (guidePurchase && (level != 1 || amount != 1)) {
            throw new IllegalArgumentException(NewYearI18n.TOY_TUTORIAL_FIRST_MACHINE);
        }
        if (guidePurchase) {
            pool = pool.stream().filter(toy -> toy.getRarity() == Rarity.COMMON).toList();
            if (pool.isEmpty()) {
                throw new IllegalStateException(NewYearI18n.TOY_TUTORIAL_MISSING_TOYS);
            }
        }
        BigNumber total = freeSpin ? null : requirePurchasePrice(player, input, level, amount);
        long cooldownMillis = freeSpin ? config.get().getFreeSpinCooldown().toMillis() : 0L;

        int freeSlots = freeToySlots(player);
        if (amount > freeSlots) {
            throw new IllegalStateException(
                    SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_SERVICE_FREE_INVENTORY_SPACE, (amount-freeSlots))
            );
        }

        List<Toy> results = new ArrayList<>(amount);
        Map<ToyDefinition, Double> weights = dropWeights(session, pool);
        double totalWeight = weights.values().stream().mapToDouble(Double::doubleValue).sum();

        for (int i = 0; i < amount; i++) {
            Toy toy = gameObjectService.create(randomDefinition(pool, weights, totalWeight), player);
            toy.setLevel(level);

            results.add(toy);
        }

        Set<String> banned = bannedToys(player, session);
        List<Toy> granted = new ArrayList<>(amount);

        try {
            for (Toy toy : results) {
                if (banned.contains(toy.getName())) {
                    continue;
                }
                if (!playerService.addItem(player, toy)) {
                    throw new IllegalStateException(
                            NewYearI18n.TOY_TOY_MACHINE_SERVICE_DISPENSE_FAILED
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

        if (freeSpin) {
            player.setNextFreeToySpinAt(System.currentTimeMillis() + cooldownMillis);
        } else {
            player.subtractResource("money", total);
        }
        player.incrementStatistic(GuideActionRequirement.TOY_MACHINE_USES, new BigNumber(amount));

        session.revision++;
        session.availableAt =
                System.currentTimeMillis() + animationMillis();

        return new DispenseResult(results, granted);
    }

    private record DispenseResult(List<Toy> rolled, List<Toy> granted) {}

    private static String banKey(Session session) {
        return "nye-toy-machine:" + session.machine.definition().getLevel();
    }

    private Set<String> bannedToys(NewYearPlayer player, Session session) {
        return FirstGiftGuide.isStage(player, "toy-machines") ? Set.of()
                : player.getLootBoxStore().getBannedRewards(banKey(session));
    }

    private void setBanned(NewYearPlayer player, Session session, ToyMachineMenuPayload.Request input) {
        if (FirstGiftGuide.isStage(player, "toy-machines")
                || definitions(session).stream().noneMatch(toy -> toy.getName().equals(input.getToyName()))) {
            throw new IllegalArgumentException(NewYearI18n.TOY_TOY_MACHINE_SERVICE_UNKNOWN_ACTION);
        }
        var banned = player.getLootBoxStore().getBannedRewards();
        if (input.isBanned()) {
            banned.put(banKey(session), input.getToyName());
        } else {
            banned.remove(banKey(session), input.getToyName());
        }
        session.revision++;
    }

    private BigNumber requirePurchasePrice(
            NewYearPlayer player, ToyMachineMenuPayload.Request input, int level, int amount
    ) {
        BigNumber price = config.get().toyPrice(level);
        if (input.getUnitPrice() == null || price.compareTo(input.getUnitPrice()) != 0) {
            throw new IllegalStateException(NewYearI18n.TOY_TOY_MACHINE_SERVICE_PRICE_CHANGED);
        }

        BigNumber total = price.multiply(amount);
        if (player.requireResource("money").getValue().lessThan(total)) {
            throw new IllegalStateException(
                    SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_SERVICE_NOT_ENOUGH_COINS, amount)
            );
        }
        return total;
    }

    private long freeSpinRemaining(NewYearPlayer player) {
        return Math.max(0L, player.getNextFreeToySpinAt() - System.currentTimeMillis());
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

    private Map<ToyDefinition, Double> dropWeights(Session session, List<ToyDefinition> pool) {
        String productId = session.machine.definition().getDonateProductId();
        ToyMachineConfig machineConfig = config.get();
        Map<Rarity, Double> chances = productId == null || productId.isBlank()
                ? machineConfig.getRegularRarityChances() : machineConfig.getDonateRarityChances();
        Map<Rarity, Double> rarityWeights = new EnumMap<>(Rarity.class);
        for (ToyDefinition toy : pool) {
            rarityWeights.merge(toy.getRarity(), toy.getChance(), Double::sum);
        }
        Map<ToyDefinition, Double> weights = new HashMap<>();
        for (ToyDefinition toy : pool) {
            double rarityWeight = rarityWeights.get(toy.getRarity());
            double rarityChance = chances.getOrDefault(toy.getRarity(), rarityWeight);
            weights.put(toy, toy.getChance() / rarityWeight * rarityChance);
        }
        return weights;
    }

    private ToyDefinition randomDefinition(List<ToyDefinition> pool, Map<ToyDefinition, Double> weights,
                                           double totalWeight) {
        double roll = ThreadLocalRandom.current().nextDouble(totalWeight);
        for (ToyDefinition definition : pool) {
            roll -= weights.get(definition);
            if (roll < 0) {
                return definition;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private List<ToyDefinition> requirePool(Session session) {
        List<ToyDefinition> pool = definitions(session);

        if (pool.isEmpty()) {
            throw new IllegalStateException(
                    NewYearI18n.TOY_TOY_MACHINE_SERVICE_NO_TOYS_IN_LOCATION
            );
        }

        return pool;
    }

    private List<Integer> claimedSlots(Session session, List<Toy> results) {
        List<ToyDefinition> pool = definitions(session);
        List<Integer> slots = new ArrayList<>(results.size());

        for (Toy toy : results) {
            for (int i = 0; i < pool.size(); i++) {
                if (pool.get(i).getName().equals(toy.getName())) {
                    slots.add(i);
                    break;
                }
            }
        }

        return slots;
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

        if (pool.isEmpty()) {
            view.setError(
                    NewYearI18n.TOY_TOY_MACHINE_SERVICE_NO_TOYS_IN_LOCATION
            );
        }

        boolean guidePurchase = FirstGiftGuide.isStage(player, "toy-machines");
        view.setBanEnabled(!guidePurchase);
        Set<String> banned = bannedToys(player, session);
        List<ToyDefinition> eligible = pool.stream()
                .filter(toy -> !guidePurchase || toy.getRarity() == Rarity.COMMON)
                .toList();
        Map<ToyDefinition, Double> weights = dropWeights(session, eligible);
        double totalChance = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        for (int i = 0; i < pool.size(); i++) {
            ToyDefinition definition = pool.get(i);

            ToyMachineMenuPayload.Slot slot =
                    new ToyMachineMenuPayload.Slot();

            slot.setRarity(definition.getRarity());
            slot.setChance(totalChance > 0 ? weights.getOrDefault(definition, 0.0) / totalChance * 100.0 : 0);
            slot.setIndex(i);
            slot.setName(definition.getName());
            slot.setBanned(banned.contains(definition.getName()));
            slot.setDisplayName(definition.getDisplayName());
            slot.setDisplay(definition.getModelDisplay());

            view.getSlots().add(slot);
        }

        view.setRevision(session.revision);

        GameResource money = player.requireResource("money");

        view.setMoney(money.getValue());
        view.setFreeToySlots(freeToySlots(player));
        view.getBalances().add(money);

        view.setToyPrice(config.get().toyPrice(
                session.machine.definition().getLevel()
        ));
        view.setAnimationMillis(animationMillis());
        view.setFreeSpinRemainingMillis(freeSpinRemaining(player));

        view.setBusyRemainingMillis(
                Math.max(
                        0,
                        session.availableAt - System.currentTimeMillis()
                )
        );

        return view;
    }

    private int freeToySlots(NewYearPlayer player) {
        var inventory = player.getInventory();
        return (int) Math.max(0, inventory.getLimit(Toy.TYPE) - inventory.countItem(Toy.SECTION, Toy.TYPE));
    }

    public void tick() {
        sessions.entrySet().removeIf(entry ->
                Bukkit.getPlayer(entry.getKey()) == null
        );

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null || !player.isModsLoaded()) {
                continue;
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
                    NewYearI18n.TOY_TOY_MACHINE_SERVICE_BUY_ACCESS_FIRST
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

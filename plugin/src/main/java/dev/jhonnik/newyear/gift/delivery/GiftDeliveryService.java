package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.ChimneyDefinition;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class GiftDeliveryService {

    private static final double MAX_DISTANCE = 4.0;
    private static final double MAX_DISTANCE_SQUARED = MAX_DISTANCE * MAX_DISTANCE;

    private final DayNightService dayNightService;
    private final SimulatorWorldService worldService;
    private final NewYearPlayerService playerService;
    private final NewYearStatService newYearStatService;

    private Map<String, List<Chimney>> chimneysByWorld = Map.of();

    private final Map<UUID, PlayerDeliveryState> statesByPlayer = new HashMap<>();
    private long observedNightSequence = -1;

    public GiftDeliveryService(
            DayNightService dayNightService,
            SimulatorWorldService worldService,
            NewYearPlayerService playerService,
            ConfigSupplier<GiftDeliveryConfig> config,
            NewYearStatService newYearStatService
    ) {
        this.dayNightService = dayNightService;
        this.worldService = worldService;
        this.playerService = playerService;
        this.newYearStatService = Objects.requireNonNull(newYearStatService);

        Objects.requireNonNull(config);
        load(config.get());
        config.onReload(this::load);
    }

    public void tick() {
        syncNight();
    }

    public List<Chimney> getChimneys() {
        return chimneysByWorld.values().stream()
                .flatMap(List::stream)
                .toList();
    }

    public Chimney getTarget(NewYearPlayer player) {
        syncNight();

        SimulatorWorld world = getUsableWorld(player);
        if (world == null) {
            return null;
        }

        String worldId = world.getId();
        List<Chimney> chimneys = chimneysByWorld.get(worldId);
        if (chimneys == null || chimneys.isEmpty()) {
            return null;
        }

        PlayerDeliveryState state = statesByPlayer.computeIfAbsent(
                player.getId(),
                ignored -> new PlayerDeliveryState()
        );

        String currentTargetId = state.getTargetId(worldId);
        if (currentTargetId != null) {
            Chimney current = findInWorld(chimneys, currentTargetId);
            if (current != null) {
                return current;
            }

            state.removeTarget(worldId);
        }

        Chimney next = chooseNext(chimneys, state.getLastDeliveredId(worldId));

        state.setTargetId(worldId, next.id());
        return next;
    }

    public boolean canUse(NewYearPlayer player, Chimney chimney) {
        if (player == null || chimney == null) {
            return false;
        }

        Chimney target = getTarget(player);

        if (target != chimney) {
            return false;
        }

        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return false;
        }

        Location location = chimney.location();
        if (location.getWorld() == null || !location.getWorld().equals(bukkitPlayer.getWorld())) {
            return false;
        }

        return bukkitPlayer.getLocation().distanceSquared(location) <= MAX_DISTANCE_SQUARED;
    }

    public DeliveryResult deliver(NewYearPlayer player, Chimney chimney, UUID giftId) {
        if (!dayNightService.isNight()) {
            return DeliveryResult.rejected("§cДоставка доступна только ночью.");
        }

        if (!canUse(player, chimney)) {
            return DeliveryResult.rejected("§cПодойдите к отмеченному для вас дымоходу.");
        }

        if (giftId == null) {
            return DeliveryResult.rejected("§cВыберите подарок.");
        }

        Gift gift = player.getInventory()
                .getItems(Gift.class)
                .stream()
                .filter(item -> giftId.equals(item.getId()))
                .findFirst()
                .orElse(null);

        if (gift == null) {
            return DeliveryResult.rejected(
                    "§cЭтого подарка больше нет в инвентаре."
            );
        }

        String worldId = chimney.worldId();
        List<Chimney> chimneys = chimneysByWorld.get(worldId);
        PlayerDeliveryState state = statesByPlayer.get(player.getId());

        if (chimneys == null || state == null) {
            return DeliveryResult.rejected("§cЦель доставки больше недоступна.");
        }

        BigNumber reward = newYearStatService.applyBonus(player, gift.getFinalPrice(), NewYearStat.INCOME_BONUS);

        playerService.takeItem(player, gift);
        player.addResource("money", reward);
        CoreApi.get().getService(IPlayerStatisticService.class)
                .addStatistic(player.getId(), Map.of("gift", 1))
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error(
                                "Failed to record delivered gift statistic. playerId={}",
                                player.getId(),
                                error
                        );
                    }
                });

        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            bukkitPlayer.playSound(
                    bukkitPlayer.getLocation(),
                    "minecraft:nye.gift_delivery_success",
                    1.0f,
                    1.0f
            );
        }

        state.recordDelivery(worldId, chimney.id());

        Chimney next = chooseNext(chimneys, chimney.id());
        state.setTargetId(worldId, next.id());

        return new DeliveryResult(
                true,
                "§aПодарок доставлен. Получено §f"
                        + reward.getFormatted()
                        + "§a. Отмечен следующий дом.",
                next
        );
    }

    private void syncNight() {
        if (!dayNightService.isNight()) {
            statesByPlayer.clear();
            observedNightSequence = -1;
            return;
        }

        long sequence = dayNightService.getNightSequence();
        if (sequence != observedNightSequence) {
            statesByPlayer.clear();
            observedNightSequence = sequence;
        }
    }

    private SimulatorWorld getUsableWorld(NewYearPlayer player) {
        if (player == null || !dayNightService.isNight()) {
            return null;
        }

        Player bukkitPlayer = player.getPlayer();
        SimulatorWorld world = player.getCurrentWorld();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()
                || world == null
                || !bukkitPlayer.getWorld().equals(world.getMap().getWorld())
                || !worldService.isAvailable(player, world)) {
            return null;
        }

        return world;
    }

    private Chimney chooseNext(List<Chimney> chimneys, String excludedId) {
        List<Chimney> candidates = chimneys.stream()
                .filter(chimney -> !chimney.id().equals(excludedId))
                .toList();

        if (candidates.isEmpty()) {
            throw new IllegalStateException("At least two chimneys are required");
        }

        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    private Chimney findInWorld(List<Chimney> chimneys, String chimneyId) {
        for (Chimney chimney : chimneys) {
            if (chimney.id().equals(chimneyId)) {
                return chimney;
            }
        }
        return null;
    }

    private void load(GiftDeliveryConfig newConfig) {
        Map<String, List<Chimney>> loaded = new HashMap<>();
        Map<String, Set<String>> idsByWorld = new HashMap<>();

        for (ChimneyDefinition definition : newConfig.getChimneys()) {
            String worldId = definition.getWorldId();

            Set<String> ids = idsByWorld.computeIfAbsent(worldId, ignored -> new HashSet<>());

            if (!ids.add(definition.getId())) {
                throw new IllegalStateException(
                        "Duplicate chimney id. worldId="
                                + worldId
                                + ", chimneyId="
                                + definition.getId()
                );
            }

            SimulatorWorld world =
                    worldService.requireWorld(worldId);

            Location location = SimulatorWorldService.requireLocation(List.of(world.getMap()), definition.getPoint());

            loaded.computeIfAbsent(worldId, ignored -> new ArrayList<>())
                    .add(new Chimney(
                            definition.getId(),
                            worldId,
                            location,
                            definition.getMarkerOffsetY(),
                            definition.getInteractionSize()
                            )
                    );
        }

        Map<String, List<Chimney>> checked = new HashMap<>();

        for (Map.Entry<String, List<Chimney>> entry : loaded.entrySet()) {
            if (entry.getValue().size() < 2) {
                throw new IllegalStateException(
                        "Gift delivery requires at least"
                                + " two chimneys. worldId="
                                + entry.getKey()
                );
            }

            checked.put(entry.getKey(), List.copyOf(entry.getValue()));
        }

        chimneysByWorld = Map.copyOf(checked);
    }

    public void resetPlayer(NewYearPlayer player) {
        statesByPlayer.remove(player.getId());
    }
}

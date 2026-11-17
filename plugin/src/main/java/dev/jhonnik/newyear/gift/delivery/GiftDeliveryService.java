package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.ChimneyDefinition;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrder;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

@Slf4j
public class GiftDeliveryService {


    private final DayNightService dayNightService;
    private final SimulatorWorldService worldService;
    private final NewYearPlayerService playerService;
    private final NewYearStatService newYearStatService;
    private final GiftOrderService orderService;
    private final GuideGiftService guideGiftService;
    private final Consumer<UUID> onDeliveryRecorded;

    private Map<String, List<Chimney>> chimneysByWorld = Map.of();

    private final Map<UUID, PlayerDeliveryState> statesByPlayer = new HashMap<>();
    private long observedNightSequence = -1;

    public GiftDeliveryService(
            DayNightService dayNightService,
            SimulatorWorldService worldService,
            NewYearPlayerService playerService,
            ConfigSupplier<GiftDeliveryConfig> config,
            NewYearStatService newYearStatService,
            GiftOrderService orderService,
            GuideGiftService guideGiftService,
            Consumer<UUID> onDeliveryRecorded
    ) {
        this.dayNightService = dayNightService;
        this.worldService = worldService;
        this.playerService = playerService;
        this.newYearStatService = Objects.requireNonNull(newYearStatService);
        this.orderService = Objects.requireNonNull(orderService);
        this.guideGiftService = guideGiftService;
        this.onDeliveryRecorded = onDeliveryRecorded;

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

    public BigNumber completeSleighDelivery(NewYearPlayer player, Gift gift, double orderBonus, Chimney chimney) {
        if (!Double.isFinite(orderBonus) || orderBonus < 0 || gift.getPrice() == null
                || !player.getInventory().getItems(Gift.class).contains(gift)) {
            throw new MenuException(NewYearI18n.GIFT_GIFT_UNAVAILABLE);
        }
        boolean tutorialDelivery = chimney != null && guideGiftService.matchesDelivery(
                player, gift.getId(), chimney.worldId(), chimney.id());
        BigNumber reward = newYearStatService.applyBonus(player, gift.getFinalPrice(), NewYearStat.INCOME_BONUS)
                .multiply(1 + orderBonus);
        playerService.takeItem(player, gift);
        player.addResource("money", reward);
        if (tutorialDelivery) {
            player.getGuideGift().setDelivered(true);
        }
        CoreApi.get().getService(IPlayerStatisticService.class).addStatistic(player.getId(), Map.of("gift", 1))
                .whenComplete((result, error) -> {
                    if (error != null) log.error("Failed to record sleigh delivery. playerId={}", player.getId(), error);
                    else onDeliveryRecorded.accept(player.getId());
                });
        return reward;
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

        if (guideGiftService.hasPendingDelivery(player)) {
            var guideGift = player.getGuideGift();

            if (!worldId.equals(guideGift.getWorldId())) {
                return null;
            }

            return findInWorld(chimneys, guideGift.getChimneyId());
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

        Chimney next = chooseNext(player, chimneys, state.getLastDeliveredId(worldId));

        state.setTargetId(worldId, next.id());
        return next;
    }

    DeliveryResult completeThrow(
            NewYearPlayer player,
            Chimney chimney,
            UUID giftId,
            double comboBonus,
            UUID orderId
    ) {
        boolean tutorialDelivery = orderId == null
                && chimney != null
                && guideGiftService.matchesDelivery(player, giftId, chimney.worldId(), chimney.id());

        if (!dayNightService.isNight() && !tutorialDelivery) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_NIGHT_ONLY);
        }

        if (chimney == null || resolveThrowTarget(player, chimney.id(), orderId) != chimney) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_TARGET_UNAVAILABLE);
        }

        if (!Double.isFinite(comboBonus) || comboBonus < 0) {
            throw new IllegalArgumentException("Combo bonus must be finite and non-negative");
        }

        if (giftId == null) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_SELECT_GIFT);
        }

        Gift gift = player.getInventory()
                .getItems(Gift.class)
                .stream()
                .filter(item -> giftId.equals(item.getId()))
                .findFirst()
                .orElse(null);

        if (gift == null) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_GIFT_MISSING);
        }

        GiftOrder order = orderId == null ? null : orderService.getActive(player);

        if (orderId != null && (order == null || !orderId.equals(order.getId()) || !order.matches(gift))) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_WRONG_GIFT);
        }

        String worldId = chimney.worldId();
        List<Chimney> chimneys = chimneysByWorld.get(worldId);
        PlayerDeliveryState state = statesByPlayer.get(player.getId());

        if (chimneys == null || (state == null && !tutorialDelivery)) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_TARGET_UNAVAILABLE);
        }

        BigNumber baseReward = newYearStatService.applyBonus(
                player,
                gift.getFinalPrice(),
                NewYearStat.INCOME_BONUS
        ).multiply(1.0 + comboBonus);

        long deliveredAt = System.currentTimeMillis();

        if (order != null && order.isExpired(deliveredAt)) {
            return DeliveryResult.rejected(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_ORDER_EXPIRED);
        }

        BigNumber extraReward = order == null
                ? BigNumber.ZERO
                : baseReward.multiply(order.getBonus(deliveredAt));

        BigNumber reward = baseReward.add(extraReward);

        playerService.takeItem(player, gift);
        player.addResource("money", reward);

        if (tutorialDelivery) {
            player.getGuideGift().setDelivered(true);
        }

        if (order != null) {
            orderService.complete(player, order, reward, extraReward);
        }

        CoreApi.get().getService(IPlayerStatisticService.class)
                .addStatistic(player.getId(), Map.of("gift", 1))
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error(
                                "Failed to record delivered gift statistic. playerId={}",
                                player.getId(),
                                error
                        );
                    } else {
                        onDeliveryRecorded.accept(player.getId());
                    }
                });

        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            Wada.get().getSoundPlayer().play(Sound.builder()
                    .url(NewYearSound.GIFT_DELIVERY_SUCCESS)
                    .location(bukkitPlayer.getLocation())
                    .volume(1.0f)
                    .pitch(1.0f)
                    .category(SoundCategory.MASTER)
                    .build(), bukkitPlayer);
        }

        if (tutorialDelivery) {

            return new DeliveryResult(
                    true,
                    SimulatorI18n.of(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_FIRST_DELIVERY, reward.getFormatted()),
                    getTarget(player),
                    reward
            );
        }

        if (order != null) {
            return new DeliveryResult(
                    true,
                    SimulatorI18n.of(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_ORDER_COMPLETED, reward.getFormatted()),
                    getTarget(player),
                    reward
            );
        }
        state.recordDelivery(worldId, chimney.id());

        Chimney next = chooseNext(player, chimneys, chimney.id());
        state.setTargetId(worldId, next.id());

        return new DeliveryResult(
                true,
                SimulatorI18n.of(NewYearI18n.GIFT_GIFT_DELIVERY_SERVICE_GIFT_DELIVERED_NEXT, reward.getFormatted()),
                next,
                reward
        );
    }

    public List<Chimney> getOrderCandidates(NewYearPlayer player) {
        if (guideGiftService.hasPendingDelivery(player)) {
            return List.of();
        }

        Chimney normal = getTarget(player);

        if (normal == null) {
            return List.of();
        }

        return chimneysByWorld.getOrDefault(normal.worldId(), List.of()).stream()
                .filter(chimney -> !chimney.id().equals(normal.id()))
                .toList();
    }

    public Chimney resolveThrowTarget(NewYearPlayer player, String chimneyId, UUID orderId) {
        SimulatorWorld world = getUsableWorld(player);

        if (world == null) {
            return null;
        }

        if (orderId != null && guideGiftService.hasPendingDelivery(player)) {
            return null;
        }

        if (orderId == null) {
            Chimney normal = getTarget(player);

            return normal != null && normal.id().equals(chimneyId) ? normal : null;
        }

        GiftOrder order = orderService.getActive(player);

        if (order == null
                || !orderId.equals(order.getId())
                || !world.getId().equals(order.getWorldId())
                || !chimneyId.equals(order.getChimney().id())) {
            return null;
        }

        return findInWorld(chimneysByWorld.getOrDefault(world.getId(), List.of()), chimneyId);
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
        if (player == null || (!dayNightService.isNight() && !guideGiftService.hasPendingDelivery(player))) {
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

    private Chimney chooseNext(NewYearPlayer player, List<Chimney> chimneys, String previousId) {
        String reservedId = orderService.getReservedChimneyId(
                player,
                chimneys.getFirst().worldId()
        );

        List<Chimney> available = chimneys.stream()
                .filter(chimney -> !chimney.id().equals(reservedId))
                .toList();

        List<Chimney> candidates = available.stream()
                .filter(chimney -> !chimney.id().equals(previousId))
                .toList();

        if (candidates.isEmpty()) {
            candidates = available;
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("No free delivery chimney");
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
                            definition.getMarkerOffsetY()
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

package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.ChimneyDefinition;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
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
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

import java.util.*;
import java.util.function.Consumer;

@Slf4j
public class GiftDeliveryService {

    private final SimulatorWorldService worldService;
    private final NewYearPlayerService playerService;
    private final NewYearStatService newYearStatService;
    private final GuideGiftService guideGiftService;
    private final Consumer<UUID> onDeliveryRecorded;

    private Map<String, List<Chimney>> chimneysByWorld = Map.of();

    public GiftDeliveryService(
            SimulatorWorldService worldService,
            NewYearPlayerService playerService,
            ConfigSupplier<GiftDeliveryConfig> config,
            NewYearStatService newYearStatService,
            GuideGiftService guideGiftService,
            Consumer<UUID> onDeliveryRecorded
    ) {
        this.worldService = worldService;
        this.playerService = playerService;
        this.newYearStatService = Objects.requireNonNull(newYearStatService);
        this.guideGiftService = guideGiftService;
        this.onDeliveryRecorded = onDeliveryRecorded;

        Objects.requireNonNull(config);
        load(config.get());
        config.onReload(this::load);
    }

    public List<Chimney> getChimneys() {
        return chimneysByWorld.values().stream()
                .flatMap(List::stream)
                .toList();
    }

    /**
     * What delivering the gift pays: its price with the income bonus of the player and the extra pay of the order.
     */
    public BigNumber reward(NewYearPlayer player, Gift gift, double orderBonus) {
        return newYearStatService.applyBonus(player, gift.getFinalPrice(), NewYearStat.INCOME_BONUS)
                .multiply(1 + orderBonus);
    }

    /**
     * Pays for the gift and takes it. The chimney is null for an order handed in at the sleigh.
     */
    public BigNumber completeSleighDelivery(NewYearPlayer player, Gift gift, double orderBonus, Chimney chimney) {
        if (!Double.isFinite(orderBonus) || orderBonus < 0 || gift.getPrice() == null
                || !player.getInventory().getItems(Gift.class).contains(gift)) {
            throw new MenuException(NewYearI18n.GIFT_GIFT_UNAVAILABLE);
        }
        boolean tutorialDelivery = chimney != null && guideGiftService.matchesDelivery(
                player, gift.getId(), chimney.worldId(), chimney.id());
        BigNumber reward = reward(player, gift, orderBonus);
        playerService.takeItem(player, gift);
        player.addResource(NewYearResource.MONEY, reward);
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
}

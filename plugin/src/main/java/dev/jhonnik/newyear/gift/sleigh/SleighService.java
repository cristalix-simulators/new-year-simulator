package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.ChimneyMarkerService;
import dev.jhonnik.newyear.gift.delivery.GiftDeliveryService;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.gift.sleigh.donate.InfiniteFuelDonateProcessor;
import dev.jhonnik.newyear.gift.sleigh.order.SleighOrderService;
import dev.jhonnik.newyear.gift.sleigh.route.SleighRoutePlanner;
import dev.jhonnik.newyear.gift.sleigh.station.SleighStationService;
import dev.jhonnik.newyear.gift.sleigh.upgrade.SleighUpgradeService;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tree.Wood;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.worldmarker.IWorldMarkerManager;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class SleighService {

    /** Drift allowed between a flying player and the sleigh, on top of the latency allowance. */
    private static final double FLIGHT_TOLERANCE = 4;
    /** Farther from its last accepted position, the player was moved by something else and the flight ends. */
    private static final double ANCHOR_DISTANCE = 4;
    private static final int MAX_REFUEL_WOOD = 100;
    private static final List<SleighUpgradeType> SLEIGH_UPGRADES = List.of(SleighUpgradeType.CAPACITY,
            SleighUpgradeType.EFFICIENCY, SleighUpgradeType.SPEED, SleighUpgradeType.PRECISION);

    private final GiftLockService giftLocks;
    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final DayNightService dayNight;
    private final GiftDeliveryService delivery;
    private final SleighOrderService orders;
    private final NewYearPlayerService players;
    private final SimulatorWorldService worlds;
    private final MessageService messages;
    private final MenuService menuService;
    private final Plugin plugin;
    private final SleighStationService stations;
    private final GuideGiftService guideGifts;
    private final GuideService guide;
    private final NewYearStatService stats;
    private final SleighUpgradeService upgrades;
    private final SleighRoutePlanner routePlanner = new SleighRoutePlanner();
    private final Map<UUID, Flight> flights = new HashMap<>();
    /** Opened at the sleigh; the orders key opens the menu anywhere, limited to the orders. */
    private final Set<UUID> atSleigh = new HashSet<>();
    private long revision;
    private long nextIdleCheck;
    private final Map<UUID, IdleState> idleStates = new HashMap<>();

    public SleighService(
            ConfigSupplier<GiftDeliveryConfig> config,
            DayNightService dayNight,
            GiftDeliveryService delivery,
            SleighOrderService orders,
            NewYearPlayerService players,
            SimulatorWorldService worlds,
            MessageService messages,
            Plugin plugin,
            SleighStationService stations,
            MenuService menuService,
            GuideGiftService guideGifts,
            GuideService guide,
            NewYearStatService stats,
            GiftLockService giftLocks,
            SleighUpgradeService upgrades
    ) {
        this.giftLocks = giftLocks;
        this.upgrades = upgrades;
        this.stats = stats;
        this.config = config;
        this.dayNight = dayNight;
        this.delivery = delivery;
        this.orders = orders;
        this.players = players;
        this.worlds = worlds;
        this.messages = messages;
        this.menuService = menuService;
        this.plugin = plugin;
        this.stations = stations;
        this.guideGifts = guideGifts;
        this.guide = guide;
    }

    private SleighConfig settings() {
        return config.get().getSleigh();
    }

    private double fuelCapacity(NewYearPlayer player) {
        return upgrades.value(player, SleighUpgradeType.CAPACITY)
                * stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_FUEL_CAPACITY);
    }

    private double fuelPerBlock(NewYearPlayer player) {
        return settings().getFuelPerBlock() * upgrades.value(player, SleighUpgradeType.EFFICIENCY)
                / stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_FUEL_EFFICIENCY);
    }

    private double blocksPerSecond(NewYearPlayer player) {
        return settings().getBlocksPerSecond() * upgrades.value(player, SleighUpgradeType.SPEED)
                * stats.getPositiveMultiplier(player, NewYearStat.SLEIGH_SPEED);
    }

    private double targetWidth(NewYearPlayer player) {
        return Math.min(1, settings().getTargetWidth() * upgrades.value(player, SleighUpgradeType.PRECISION));
    }

    public void open(NewYearPlayer player) {
        atSleigh.add(player.getId());
        send(player, null, true, true, "", "");
    }

    public void openOrders(NewYearPlayer player) {
        atSleigh.remove(player.getId());
        send(player, null, true, false, "", "");
    }

    public void restoreFlight(NewYearPlayer player) {
        if (isFlying(player.getId())) {
            send(player, null, false, "");
        }
    }

    public void refresh(NewYearPlayer player) {
        Flight flight = flights.get(player.getId());
        if (flight != null && hasUnlimitedFuel(player)) {
            refundUnusedFuel(player, flight);
        }
        send(player, null, false, "");
    }

    private boolean hasUnlimitedFuel(NewYearPlayer player) {
        return player.hasPerk(InfiniteFuelDonateProcessor.ID);
    }

    public Chimney getCurrentTarget(NewYearPlayer player) {
        Flight flight = flights.get(player.getId());
        return flight == null || flight.returning ? null : flight.target;
    }

    public void shutdown() {
        for (UUID id : List.copyOf(flights.keySet())) {
            Player bukkit = Bukkit.getPlayer(id);
            if (bukkit != null) {
                NewYearPlayer player = bukkit.getBungeePlayer();
                if (player != null) {
                    finish(player, NewYearI18n.SLEIGH_FLIGHT_COMPLETE);
                }
            }
        }
        flights.clear();
        atSleigh.clear();
        orders.clear();
        idleStates.clear();
    }

    public void handle(NewYearPlayer player, SleighPayload.Request request) {
        if (request.getRequestId() == null || request.getAction() == null) {
            return;
        }
        String error = "";
        try {
            require(settings().isEnabled() || request.getAction() == SleighPayload.Action.STOP,
                    NewYearI18n.SLEIGH_DELIVERY_UNAVAILABLE);
            Flight flight = flights.get(player.getId());
            switch (request.getAction()) {
                case OPEN -> {
                    open(player);
                    return;
                }
                case REFUEL -> {
                    requireAtSleigh(player);
                    refuel(player, request.getWoodCount());
                }
                case START -> {
                    requireAtSleigh(player);
                    start(player, request.isOrdersMode());
                }
                case CANCEL_ORDER -> {
                    require(flight == null, NewYearI18n.SLEIGH_CANCEL_DURING_FLIGHT);
                    player.getCraftDelivery().getOrders().removeIf(order -> order.getId().equals(request.getOrderId()));
                }
                case HAND_IN -> {
                    requireAtSleigh(player);
                    handIn(player, flight, request.getOrderId());
                }
                case HAND_IN_GIFTS -> {
                    requireAtSleigh(player);
                    handInGifts(player, flight, request.getGiftIds());
                }
                case UPGRADE -> {
                    requireAtSleigh(player);
                    upgrades.buy(player, request.getUpgrade());
                }
                case STOP -> {
                    require(flight != null && flight.id.equals(request.getSessionId()), NewYearI18n.SLEIGH_FLIGHT_ALREADY_COMPLETE);
                    if (!flight.returning) {
                        returnHome(player, flight, NewYearI18n.SLEIGH_RETURN_TO_STATION);
                    }
                }
                case HIT -> {
                    // A late press: the result was already sent when the window closed.
                    if (flight == null || !flight.id.equals(request.getSessionId())
                            || !flight.window || !Objects.equals(flight.attempt, request.getAttemptId())) {
                        break;
                    }
                    double progress = pressedAt(flight, request.getElapsedMillis()) / (double) flight.duration;
                    boolean hit = Math.abs(progress - flight.center) <= targetWidth(player) / 2;
                    flight.window = false;
                    flight.attempt = null;
                    if (hit) {
                        Gift gift = findGift(player, flight.giftId);
                        if (gift == null) {
                            error = NewYearI18n.SLEIGH_GIFT_MISSING;
                            nextLeg(player, flight);
                            break;
                        }
                        CraftDeliveryState.Order order = flight.orderId == null ? null : player.getCraftDelivery().getOrders()
                                .stream().filter(value -> value.getId().equals(flight.orderId)
                                && gift.getId().equals(value.getGiftId())).findFirst().orElse(null);
                        if (flight.orderId != null && order == null) {
                            error = NewYearI18n.SLEIGH_ORDER_MISSING;
                            nextLeg(player, flight);
                            break;
                        }
                        boolean tutorialDelivery = flight.target != null && guideGifts.matchesDelivery(
                                player, gift.getId(), flight.worldId, flight.target.id());
                        if (flight.guideFlight && !dayNight.isNight() && !tutorialDelivery) {
                            returnHome(player, flight, NewYearI18n.SLEIGH_MORNING);
                            break;
                        }
                        double bonus = (order == null ? 0 : order.bonusFor(gift)) + flightBonus(flight);
                        BigNumber paid = delivery.completeSleighDelivery(player, gift, bonus, 1, flight.target);
                        if (order != null) {
                            player.getCraftDelivery().getOrders().remove(order);
                            flight.deliveredOrders++;
                        }
                        NotificationService.success(player, NewYearI18n.SLEIGH_GIFT_DELIVERED, paid.getFormatted());
                        flight.message = "";
                        if (tutorialDelivery) {
                            returnHome(player, flight, NewYearI18n.SLEIGH_FIRST_GIFT_DELIVERED);
                            break;
                        }
                    } else {
                        flight.message = NewYearI18n.SLEIGH_MISSED_GIFT;
                    }
                    flight.lastOrderId = flight.orderId;
                    nextLeg(player, flight);
                }
            }

        } catch (MenuException exception) {
            error = exception.getMessage();
        }
        send(player, request.getRequestId(), false, "", flights.containsKey(player.getId()) ? error : "");
        if (!flights.containsKey(player.getId()) && !error.isEmpty()) {
            menuService.showError(player, error);
        }
    }

    private void refuel(NewYearPlayer player, int count) {
        require(!hasUnlimitedFuel(player), NewYearI18n.SLEIGH_UNLIMITED_REFUEL);
        require(!flights.containsKey(player.getId()), NewYearI18n.SLEIGH_REFUEL_BEFORE_FLIGHT);
        require(count > 0 && count <= MAX_REFUEL_WOOD, NewYearI18n.SLEIGH_INVALID_WOOD_AMOUNT);
        var world = player.getCurrentWorld();
        require(world != null && worlds.isAvailable(player, world), NewYearI18n.SLEIGH_LOCATION_UNAVAILABLE);
        String worldId = world.getId();
        double fuel = fuel(player, worldId);
        int needed = (int) Math.ceil((fuelCapacity(player) - fuel) / settings().getFuelPerWood());
        int amount = Math.min(count, needed);
        require(amount > 0, NewYearI18n.SLEIGH_TANK_FULL);
        List<Wood> wood = player.getInventory().getItems(Wood.class).stream()
                .filter(item -> item.getLevel() == world.getIndex() + 1 && item.getQuantity().greaterThan(0)).toList();
        require(wood.stream().mapToDouble(item -> item.getQuantity().toDouble()).sum() >= amount,
                SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_NEEDED, amount));
        int remaining = amount;
        for (Wood item : wood) {
            int take = (int) Math.min(remaining, item.getQuantity().toLong());
            if (take > 0) {
                players.takeItem(player, item, new BigNumber(take));
            }
            remaining -= take;
            if (remaining == 0) {
                break;
            }
        }
        setFuel(player, worldId, Math.min(fuelCapacity(player), fuel + amount * settings().getFuelPerWood()));
    }

    private void requireHandInAllowed(NewYearPlayer player, Flight flight) {
        require(flight == null, NewYearI18n.SLEIGH_HAND_IN_DURING_FLIGHT);
        require(stations.isNear(player), NewYearI18n.SLEIGH_NEAR_STATION);
        require(dayNight.isNight(), NewYearI18n.SLEIGH_HAND_IN_NIGHT_ONLY);
    }

    private void requireAtSleigh(NewYearPlayer player) {
        require(atSleigh.contains(player.getId()), NewYearI18n.SLEIGH_TAB_AT_SLEIGH);
    }

    private void handIn(NewYearPlayer player, Flight flight, UUID orderId) {
        requireHandInAllowed(player, flight);
        require(!guideGifts.hasPendingDelivery(player), NewYearI18n.SLEIGH_TUTORIAL_GIFT_FIRST);
        CraftDeliveryState.Order order = player.getCraftDelivery().getOrders().stream()
                .filter(value -> value.getId().equals(orderId)).findFirst().orElse(null);
        require(order != null, NewYearI18n.SLEIGH_ORDER_MISSING);
        Gift gift = findGift(player, order.getGiftId());
        require(gift != null && order.matches(gift), NewYearI18n.SLEIGH_CRAFT_ORDER_GIFT);
        BigNumber paid = delivery.completeSleighDelivery(player, gift, order.bonusFor(gift), 1, null);
        player.getCraftDelivery().getOrders().remove(order);
        NotificationService.success(player, NewYearI18n.SLEIGH_ORDER_HANDED_IN, paid.getFormatted());
    }

    private List<Gift> availableGifts(NewYearPlayer player) {
        Set<UUID> locked = giftLocks.lockedGiftIds(player);
        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> gift.getId() != null && gift.getPrice() != null && !locked.contains(gift.getId()))
                .toList();
    }

    private void handInGifts(NewYearPlayer player, Flight flight, List<UUID> ids) {
        requireHandInAllowed(player, flight);
        var world = player.getCurrentWorld();
        require(world != null && worlds.isAvailable(player, world), NewYearI18n.SLEIGH_LOCATION_UNAVAILABLE);
        require(ids != null && !ids.isEmpty(), NewYearI18n.SLEIGH_GIFT_HAND_IN_SELECT);
        Map<UUID, Gift> available = new HashMap<>();
        for (Gift gift : availableGifts(player)) {
            available.put(gift.getId(), gift);
        }
        require(ids.size() <= available.size(), NewYearI18n.GIFT_GIFT_UNAVAILABLE);
        List<Gift> selected = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            Gift gift = available.remove(id);
            require(gift != null, NewYearI18n.GIFT_GIFT_UNAVAILABLE);
            selected.add(gift);
        }
        BigNumber paid = BigNumber.ZERO;
        for (Gift gift : selected) {
            paid = paid.add(delivery.completeSleighDelivery(player, gift, 0, settings().getHandInShare(), null));
        }
        NotificationService.success(player, NewYearI18n.SLEIGH_GIFT_HAND_IN_SUCCESS, selected.size(), paid.getFormatted());
    }

    private List<SleighPayload.GiftView> giftViews(NewYearPlayer player) {
        if (!stations.isNear(player)) {
            return List.of();
        }
        return availableGifts(player).stream().map(gift -> {
            SleighPayload.GiftView view = new SleighPayload.GiftView();
            view.setId(gift.getId());
            view.setName(gift.getDisplayName());
            view.setModel(gift.getDisplay());
            view.setRarity(gift.getRarity());
            view.setPayout(delivery.reward(player, gift, 0, settings().getHandInShare()));
            view.setFlightPayout(delivery.reward(player, gift, settings().getRegularFlightBonus(), 1));
            return view;
        }).toList();
    }

    private double flightBonus(Flight flight) {
        if (!flight.ordersMode) {
            return flight.guideFlight ? 0 : settings().getRegularFlightBonus();
        }
        return Math.min(settings().getMaximumFlightBonus(), settings().getFlightBonusPerDelivery() * (flight.deliveredOrders + 1));
    }

    private void openWindow(Flight flight, long now) {
        flight.from = flight.to.clone();
        flight.window = true;
        flight.attempt = UUID.randomUUID();
        flight.phaseAt = now;
        flight.duration = settings().getWindowMillis();
        flight.center = ThreadLocalRandom.current().nextDouble(0.25, 0.75);
    }

    private void start(NewYearPlayer player, boolean ordersMode) {
        require(!flights.containsKey(player.getId()), NewYearI18n.SLEIGH_FLIGHT_ALREADY_STARTED);
        var world = player.getCurrentWorld();
        boolean guideFlight = !ordersMode && isGuideDepartureAllowed(player, world);
        require(dayNight.isNight() || guideFlight, NewYearI18n.SLEIGH_NIGHT_ONLY);
        require(!ordersMode || !guideGifts.hasPendingDelivery(player), NewYearI18n.SLEIGH_TUTORIAL_GIFT_FIRST);
        require(stations.isNear(player), NewYearI18n.SLEIGH_NEAR_STATION);
        require(world != null && worlds.isAvailable(player, world), NewYearI18n.SLEIGH_LOCATION_UNAVAILABLE);
        List<Chimney> targets = delivery.getChimneys().stream().filter(target -> world.getId().equals(target.worldId())).toList();
        require(!targets.isEmpty(), NewYearI18n.SLEIGH_NO_DELIVERY_ADDRESSES);
        Flight flight = new Flight(player.getPlayer(), world.getId(), ordersMode, guideFlight, targets,
                stations.find(player));
        flight.height = flight.home.getY() + settings().getAltitude();
        require(chooseGift(player, flight) != null, ordersMode ? NewYearI18n.SLEIGH_CRAFT_ORDER_GIFT : NewYearI18n.SLEIGH_NO_REGULAR_GIFTS);
        Location takeoff = flight.home.clone();
        takeoff.setY(flight.height);
        double cost = flight.home.distance(takeoff) * fuelPerBlock(player);
        require(hasUnlimitedFuel(player) || fuel(player, flight.worldId) >= cost * 2 + 1, NewYearI18n.SLEIGH_INSUFFICIENT_DEPARTURE_FUEL);
        route(player, flight, takeoff, false);
        flights.put(player.getId(), flight);
        setWorldEffectsSuppressed(player.getPlayer(), true);
        hideFlightMarkers(player.getPlayer(), flight);
        hideFlyingPlayer(player.getPlayer(), flight);
        player.getPlayer().setAllowFlight(true);
        player.getPlayer().setFlying(true);
    }

    public void tick() {
        long now = System.currentTimeMillis();
        boolean updateIdle = now >= nextIdleCheck;
        if (updateIdle) {
            nextIdleCheck = now + 1000;
        }
        for (Player bukkit : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkit.getBungeePlayer();
            if (player == null || !player.isModsLoaded()) {
                continue;
            }
            if (settings().isEnabled() && updateIdle) {
                orders.tick(player, now);
            }
            Flight flight = flights.get(player.getId());
            if (flight == null) {
                if (!updateIdle) {
                    continue;
                }
                // Polled: perks, the inventory and the guide have no change events.
                IdleState state = idleState(player);
                if (!state.equals(idleStates.put(player.getId(), state))) {
                    send(player, null, false, "");
                }
                continue;
            }
            if (!settings().isEnabled() || !bukkit.getWorld().equals(flight.home.getWorld())
                    || bukkit.getLocation().distanceSquared(flight.anchor) > ANCHOR_DISTANCE * ANCHOR_DISTANCE
                    || bukkit.isDead()) {
                finish(player, NewYearI18n.SLEIGH_FLIGHT_COMPLETE);
                continue;
            }
            if (updateIdle) {
                // Wada markers have no events, so markers added mid-flight are hidden here.
                hideFlightMarkers(bukkit, flight);
            }
            Location nextPosition = position(flight, now);
            if (!routePlanner.isClear(flight.lastSafe, nextPosition)) {
                finish(player, NewYearI18n.SLEIGH_BLOCKED_ROUTE);
                continue;
            }
            flight.lastSafe = nextPosition;
            // The client moves the player itself; one left behind by lag is pulled to the sleigh.
            if (now >= flight.nextAnchorAt) {
                flight.nextAnchorAt = now + 1000;
                Location expected = position(flight, now);
                double tolerance = flightTolerance(player);
                if (bukkit.getLocation().distanceSquared(expected) > tolerance * tolerance) {
                    flight.anchor = expected;
                    if (!bukkit.teleport(expected)) {
                        finish(player, NewYearI18n.SLEIGH_FLIGHT_ABORTED);
                        continue;
                    }
                }
                bukkit.setFallDistance(0);
            }
            if (((!flight.guideFlight && !dayNight.isNight())
                    || now - flight.startedAt > settings().getMaximumFlightSeconds() * 1000L)
                    && !flight.returning && !flight.window) {
                returnHome(player, flight, NewYearI18n.SLEIGH_RETURN_AFTER_FLIGHT);
                send(player, null, false, "");
                continue;
            }
            // Kept open past its visible end so that a press sent in time still arrives.
            long latency = flight.window ? settings().getMaxLatencyMillis() : 0;
            if (now < flight.phaseAt + flight.duration + latency) {
                continue;
            }
            if (!flight.window) {
                flight.reservedFuel = 0;
            }
            if (!flight.window && !flight.returning
                    && flight.history.getLast().distanceSquared(flight.to) > 0.01) {
                flight.history.add(flight.to.clone());
            }
            if (flight.window) {
                flight.window = false;
                flight.attempt = null;
                flight.message = NewYearI18n.SLEIGH_GIFT_RETAINED;
                flight.lastOrderId = flight.orderId;
                nextLeg(player, flight);

            } else if (!flight.path.isEmpty()) {
                leg(player, flight, flight.path.removeFirst(), flight.returning);

            } else if (flight.returning) {
                finish(player, NewYearI18n.SLEIGH_STATION_REACHED);
                continue;
            }
            else if (flight.target == null) {
                nextLeg(player, flight);
            }
            else {
                openWindow(flight, now);
            }
            send(player, null, false, "");
        }
    }

    /**
     * The client counts from the arrival of the window, so its time lags the server by the latency, which is
     * trusted up to the configured limit.
     */
    private long pressedAt(Flight flight, long clientElapsed) {
        long serverElapsed = System.currentTimeMillis() - flight.phaseAt;
        long pressed = Math.max(serverElapsed - settings().getMaxLatencyMillis(), Math.min(serverElapsed, clientElapsed));
        return Math.max(0, Math.min(flight.duration, pressed));
    }

    private boolean isGuideDepartureAllowed(NewYearPlayer player, SimulatorWorld world) {
        return world != null && guideGifts.hasPendingDelivery(player)
                && world.getId().equals(player.getGuideGift().getWorldId());
    }

    private IdleState idleState(NewYearPlayer player) {
        List<OrderState> orderStates = player.getCraftDelivery().getOrders().stream()
                .map(order -> new OrderState(order.getId(), order.getGiftId(), payout(player, order))).toList();
        return idleState(player, orderStates, giftViews(player), affordableUpgrades(player));
    }

    private IdleState idleState(NewYearPlayer player, List<OrderState> orderStates,
                                List<SleighPayload.GiftView> gifts, List<Boolean> affordableUpgrades) {
        SimulatorWorld world = player.getCurrentWorld();
        return new IdleState(world, player.getPlayer().getWorld().getUID(), settings(), stations.find(player),
                dayNight.isNight(), isGuideDepartureAllowed(player, world), hasUnlimitedFuel(player),
                player.hasPerk(settings().getFastOrdersPerkId()), fuel(player, world == null ? "" : world.getId()),
                orderStates, gifts, orders.slots(player), affordableUpgrades);
    }

    private BigNumber payout(NewYearPlayer player, CraftDeliveryState.Order order) {
        Gift gift = findGift(player, order.getGiftId());
        return gift == null ? null : delivery.reward(player, gift, order.bonusFor(gift), 1);
    }

    private record OrderState(UUID id, UUID giftId, BigNumber payout) {

    }

    private record IdleState(SimulatorWorld world, UUID map, SleighConfig settings, Location station, boolean night,
            boolean guideDepartureAllowed, boolean unlimitedFuel, boolean fastOrders,
            double fuel, List<OrderState> orders, List<SleighPayload.GiftView> gifts, int slots,
            List<Boolean> affordableUpgrades) {
    }

    private Gift chooseGift(NewYearPlayer player, Flight flight) {
        if (!flight.ordersMode && guideGifts.hasPendingDelivery(player)) {
            require(flight.worldId.equals(player.getGuideGift().getWorldId()), NewYearI18n.SLEIGH_TUTORIAL_FIRST_LOCATION);
            flight.orderId = null;
            return findGift(player, player.getGuideGift().getGiftId());
        }
        if (flight.ordersMode) {
            for (int pass = 0; pass < 2; pass++) {
                for (CraftDeliveryState.Order order : player.getCraftDelivery().getOrders()) {
                    if (pass == 0 && order.getId().equals(flight.lastOrderId)) {
                        continue;
                    }
                    Gift gift = findGift(player, order.getGiftId());
                    if (gift != null) {
                        flight.orderId = order.getId();
                        return gift;
                    }
                }
            }
            return null;
        }
        flight.orderId = null;
        return availableGifts(player).stream()
                .min(Comparator.comparing(Gift::getFinalPrice)).orElse(null);
    }

    private void nextLeg(NewYearPlayer player, Flight flight) {
        if (!dayNight.isNight() && (!flight.guideFlight || !isGuideDepartureAllowed(player, player.getCurrentWorld()))) {
            returnHome(player, flight, NewYearI18n.SLEIGH_MORNING);
            return;
        }
        Gift gift = chooseGift(player, flight);
        if (gift == null) {
            returnHome(player, flight, NewYearI18n.SLEIGH_ALL_GIFTS_DELIVERED);
            return;
        }
        flight.giftId = gift.getId();
        flight.giftName = gift.getDisplayName();
        flight.giftModel = gift.getDisplay();
        List<Chimney> candidates = flight.targets.stream()
                .filter(target -> flight.target == null || !target.id().equals(flight.target.id()))
                .collect(Collectors.toCollection(ArrayList::new));
        if (guideGifts.hasPendingDelivery(player) && player.getGuideGift().matchesGift(flight.giftId)) {
            candidates = flight.targets.stream()
                    .filter(target -> target.id().equals(player.getGuideGift().getChimneyId()))
                    .collect(Collectors.toCollection(ArrayList::new));
        }
        Collections.shuffle(candidates);
        for (Chimney target : candidates) {
            Location destination = target.location().clone();
            destination.setY(destination.getY() + settings().getAltitude());
            try {
                route(player, flight, destination, false);
                flight.target = target;
                return;

            } catch (MenuException ignored) {
                // Try another house.
            }
        }
        returnHome(player, flight, NewYearI18n.SLEIGH_NO_SAFE_FUEL_ROUTE);
    }

    private void route(NewYearPlayer player, Flight flight, Location destination, boolean returning) {
        List<Location> points;
        double availableFuel = fuel(player, flight.worldId);
        if (returning) {
            points = returnPath(flight);
            try {
                List<Location> direct = routePlanner.plan(flight.to, destination, settings().getObstacleClearance());
                if (routePlanner.distance(flight.to, direct) <= routePlanner.distance(flight.to, points)) {
                    points = direct;
                }
            } catch (MenuException ignored) {
                // The already traveled route remains a valid fallback without preflighting the whole map.
            }
        } else {
            points = routePlanner.plan(flight.to, destination, settings().getObstacleClearance());
        }
        double distance = routePlanner.distance(flight.to, points);
        double reserve = returning ? 0 : routePlanner.distance(flight.home, flight.history) + distance;
        require(hasUnlimitedFuel(player) || availableFuel + 1.0E-9 >= (distance + reserve) * fuelPerBlock(player),
                NewYearI18n.SLEIGH_INSUFFICIENT_ROUND_TRIP_FUEL);
        flight.path.clear();
        flight.path.addAll(points);
        leg(player, flight, flight.path.removeFirst(), returning);
    }

    private List<Location> returnPath(Flight flight) {
        List<Location> points = new ArrayList<>();
        Location previous = flight.to;
        for (int index = flight.history.size() - 1; index >= 0; index--) {
            Location point = flight.history.get(index);
            if (previous.distanceSquared(point) > 0.01) {
                points.add(point.clone());
                previous = point;
            }
        }
        if (points.isEmpty()) {
            points.add(flight.home.clone());
        }
        return points;
    }

    private void returnHome(NewYearPlayer player, Flight flight, String reason) {
        Location current = position(flight, System.currentTimeMillis());
        refundUnusedFuel(player, flight);
        flight.message = reason;
        flight.window = false;
        flight.attempt = null;
        flight.from = current.clone();
        flight.to = current;
        flight.lastSafe = current.clone();
        flight.phaseAt = System.currentTimeMillis();
        flight.duration = 0;
        try {
            route(player, flight, flight.home, true);

        } catch (MenuException exception) {
            finish(player, NewYearI18n.SLEIGH_UNSAFE_RETURN);
        }
    }

    private Location position(Flight flight, long now) {
        double t = Math.max(0, Math.min(1, (now - flight.phaseAt) / (double) Math.max(1, flight.duration)));
        return flight.from.clone().add(flight.to.toVector().subtract(flight.from.toVector()).multiply(t));
    }

    private void leg(NewYearPlayer player, Flight flight, Location destination, boolean returning) {
        flight.from = flight.to.clone();
        flight.to = destination.clone();
        flight.returning = returning;
        double distance = flight.from.distance(destination);
        flight.reservedFuel = hasUnlimitedFuel(player) ? 0 : distance * fuelPerBlock(player);
        if (flight.reservedFuel > 0) {
            setFuel(player, flight.worldId, Math.max(0, fuel(player, flight.worldId) - flight.reservedFuel));
        }
        flight.phaseAt = System.currentTimeMillis();
        flight.duration = Math.max(1000L, (long) (distance / blocksPerSecond(player) * 1000));
    }

    private void finish(NewYearPlayer player, String message) {
        Flight flight = flights.remove(player.getId());
        if (flight != null) {
            refundUnusedFuel(player, flight);
            restorePlayer(player.getPlayer(), flight, true);
        }
        send(player, null, false, message);
    }

    private void refundUnusedFuel(NewYearPlayer player, Flight flight) {
        double remaining = flight.window ? 0 : 1 - Math.min(1, viewElapsed(flight) / (double) Math.max(1, flight.duration));
        double unused = flight.reservedFuel * remaining;
        if (unused > 0) {
            setFuel(player, flight.worldId, Math.min(fuelCapacity(player), fuel(player, flight.worldId) + unused));
        }
        flight.reservedFuel = 0;
    }

    private void hideFlyingPlayer(Player target, Flight flight) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(target) || !viewer.canSee(target)) {
                continue;
            }
            flight.hiddenFrom.add(viewer.getUniqueId());
            viewer.hidePlayer(plugin, target);
        }
    }

    private void restorePlayer(Player player, Flight flight, boolean returnToHome) {
        if (returnToHome && !player.isDead() && player.getWorld().equals(flight.home.getWorld())
                && player.getLocation().distanceSquared(flight.anchor) <= ANCHOR_DISTANCE * ANCHOR_DISTANCE) {
            player.teleport(flight.home);
        }
        player.setAllowFlight(flight.allowedFlight);
        player.setFlying(flight.wasFlying && flight.allowedFlight);
        player.setFallDistance(0);
        for (WorldMarker marker : visibleWorldMarkers(player)) {
            if (flight.hiddenMarkers.contains(marker.getUuid())) {
                marker.send(List.of(player));
            }
        }
        setWorldEffectsSuppressed(player, false);
        for (UUID id : flight.hiddenFrom) {
            Player viewer = Bukkit.getPlayer(id);
            if (viewer == null) {
                continue;
            }
            NewYearPlayer viewerState = viewer.getBungeePlayer();
            if (viewerState != null && viewerState.getSettings().isHidePlayers()) {
                continue;
            }
            viewer.showPlayer(plugin, player);
        }
        flight.hiddenFrom.clear();
    }

    private void setWorldEffectsSuppressed(Player player, boolean suppressed) {
        NewYearPlayer state = player.getBungeePlayer();
        if (state == null || state.isWorldEffectsSuppressed() == suppressed) {
            return;
        }
        state.setWorldEffectsSuppressed(suppressed);
        var auras = Wada.get().getAuraManager();
        auras.refreshOwnAura(player);
        auras.refreshOthersAuras(player);
        guide.refreshWorldHints(state);
    }

    private static void hideFlightMarkers(Player player, Flight flight) {
        Set<UUID> visibleIds = new HashSet<>();
        for (WorldMarker marker : visibleWorldMarkers(player)) {
            if (!ChimneyMarkerService.MARKER_KEY.equals(marker.getKey())) {
                visibleIds.add(marker.getUuid());
                if (flight.hiddenMarkers.add(marker.getUuid())) {
                    marker.remove(List.of(player));
                }
            }
        }
        flight.hiddenMarkers.retainAll(visibleIds);
    }

    private static Set<WorldMarker> visibleWorldMarkers(Player player) {
        IWorldMarkerManager markers = Wada.get().getWorldMarkerManager();
        Set<WorldMarker> visible = new HashSet<>(markers.getMarkers(player));
        for (WorldMarker marker : markers.getMarkersById().values()) {
            if (player.getWorld().equals(marker.getLocation().getWorld())) {
                visible.add(marker);
            }
        }
        return visible;
    }

    private Gift findGift(NewYearPlayer player, UUID id) {
        return id == null ? null : player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> id.equals(gift.getId())).findFirst().orElse(null);
    }

    private double fuel(NewYearPlayer player, String worldId) {
        return player.getCraftDelivery().getFuelByWorld().getOrDefault(worldId, 0.0);
    }

    private void setFuel(NewYearPlayer player, String worldId, double amount) {
        player.getCraftDelivery().getFuelByWorld().put(worldId, amount);
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new MenuException(message);
        }
    }

    private double[] coordinates(Location location) {
        return new double[] {
            location.getX(), location.getY(), location.getZ()
        };
    }

    private long viewElapsed(Flight flight) {
        return Math.max(0, System.currentTimeMillis() - flight.phaseAt);
    }

    private void send(NewYearPlayer player, UUID requestId, boolean open, String message) {
        send(player, requestId, open, message, "");
    }

    private void send(NewYearPlayer player, UUID requestId, boolean open, String message, String error) {
        send(player, requestId, open, false, message, error);
    }

    private void send(NewYearPlayer player, UUID requestId, boolean open, boolean delivery, String message,
                      String error) {
        SleighPayload.View view = new SleighPayload.View();
        view.setError(error);
        view.setRequestId(requestId);
        view.setOpen(open);
        view.setDelivery(delivery);
        view.setRevision(++revision);
        view.setNight(dayNight.isNight());
        view.setGuideDepartureAllowed(isGuideDepartureAllowed(player, player.getCurrentWorld()));
        view.setMessage(message);
        view.setCapacity(fuelCapacity(player));
        view.setModel(settings().getModel());
        view.setCameraHeight(settings().getCameraHeight());
        view.setCameraSide(settings().getCameraSide());
        view.setModelYaw(settings().getModelYaw());
        view.setRiderOffset(settings().getRiderOffset());
        view.setUnlimitedFuel(hasUnlimitedFuel(player));
        view.setNearStation(stations.isNear(player));
        if (player.getCurrentWorld() != null) {
            view.setFuel(fuel(player, player.getCurrentWorld().getId()));
            int woodLevel = player.getCurrentWorld().getIndex() + 1;
            view.setWoodLevel(woodLevel);
            BigNumber wood = player.getInventory().getItems(Wood.class).stream()
                    .filter(item -> item.getLevel() == woodLevel && item.getQuantity().greaterThan(0))
                    .map(Wood::getQuantity)
                    .reduce(BigNumber.ZERO, BigNumber::add);
            double fuelPerWood = settings().getFuelPerWood();
            view.setAvailableWood(wood);
            view.setFuelPerWood(fuelPerWood);
            double needed = Math.ceil((view.getCapacity() - view.getFuel()) / fuelPerWood);
            view.setMaxRefuelWood((int) Math.max(0, Math.min(MAX_REFUEL_WOOD, Math.min(wood.toDouble(), needed))));
        }
        view.setNextOrderMillis(player.getCraftDelivery().getRemainingOrderMillis());
        view.setFlightBonusPerDelivery(settings().getFlightBonusPerDelivery());
        view.setRegularFlightBonus(settings().getRegularFlightBonus());
        view.setHandInShare(settings().getHandInShare());
        view.setMaximumFlightBonus(settings().getMaximumFlightBonus());
        int slots = orders.slots(player);
        view.setOrderTimerRate(player.getCraftDelivery().getOrders().size() >= slots ? 0 : orders.timerRate(player));
        view.setSlots(slots);
        SleighConfig.SlotUpgrade upgrade = orders.nextSlotUpgrade(player);
        if (upgrade != null) {
            view.setNextSlots(upgrade.getSlots());
            view.setSlotUpgradeCost(upgrade.getCost());
            view.setSlotUpgradeAffordable(upgrades.canAfford(player, upgrade.getCost()));
        }
        List<Boolean> affordableUpgrades = new ArrayList<>();
        affordableUpgrades.add(view.isSlotUpgradeAffordable());
        for (SleighUpgradeType type : SLEIGH_UPGRADES) {
            SleighPayload.UpgradeView upgradeView = upgradeView(player, type);
            view.getUpgrades().add(upgradeView);
            affordableUpgrades.add(upgradeView.isAffordable());
        }
        List<OrderState> orderStates = new ArrayList<>();
        for (CraftDeliveryState.Order order : player.getCraftDelivery().getOrders()) {
            SleighPayload.OrderView orderView = orderView(player, order);
            view.getOrders().add(orderView);
            orderStates.add(new OrderState(order.getId(), order.getGiftId(), orderView.getPayout()));
        }
        Flight flight = flights.get(player.getId());
        if (flight == null) {
            List<SleighPayload.GiftView> gifts = giftViews(player);
            view.setGifts(gifts);
            idleStates.put(player.getId(), idleState(player, orderStates, gifts, affordableUpgrades));
        } else {
            long remainingMillis = Math.max(0, flight.duration - viewElapsed(flight));
            double rate = flight.window || hasUnlimitedFuel(player) ? 0 : flight.reservedFuel / Math.max(1, flight.duration);
            // The leg is reserved up front; display only the fuel consumed along the traveled distance.
            view.setFuel(fuel(player, flight.worldId) + remainingMillis * rate);
            view.setFuelPerMillis(rate);
            view.setFlying(true);
            view.setSessionId(flight.id);
            view.setAttemptId(flight.attempt);
            view.setReturning(flight.returning);
            view.setOrdersMode(flight.ordersMode);
            view.setWindow(flight.window);
            view.setFlightBonus(flightBonus(flight));
            view.setFrom(coordinates(flight.from));
            view.setTo(coordinates(flight.to));
            view.setGiftName(flight.giftName);
            view.setElapsedMillis(Math.max(0, System.currentTimeMillis() - flight.phaseAt));
            view.setDurationMillis(flight.duration);
            view.setGiftModel(flight.giftModel);
            if (flight.target != null) {
                view.setDropTarget(coordinates(flight.target.location()));
            }
            view.setTargetCenter(flight.center);
            view.setTargetWidth(targetWidth(player));
            if (message.isEmpty()) {
                view.setMessage(flight.message);
            }
        }
        messages.send(player.getPlayer(), SleighPayload.UPDATE, view);
    }

    private SleighPayload.UpgradeView upgradeView(NewYearPlayer player, SleighUpgradeType type) {
        SleighPayload.UpgradeView data = new SleighPayload.UpgradeView();
        data.setType(type);
        data.setLevel(upgrades.level(player, type));
        data.setMaximumLevel(upgrades.maximumLevel(type));
        data.setCurrent(upgrades.bonus(type, upgrades.value(player, type)));
        SleighConfig.UpgradeLevel next = upgrades.next(player, type);
        if (next != null) {
            data.setNext(upgrades.bonus(type, next.getValue()));
            data.setCost(next.getCost());
            data.setAffordable(upgrades.canAfford(player, next.getCost()));
        }
        return data;
    }

    private List<Boolean> affordableUpgrades(NewYearPlayer player) {
        List<Boolean> affordable = new ArrayList<>();
        SleighConfig.SlotUpgrade slots = orders.nextSlotUpgrade(player);
        affordable.add(slots != null && upgrades.canAfford(player, slots.getCost()));
        for (SleighUpgradeType type : SLEIGH_UPGRADES) {
            SleighConfig.UpgradeLevel next = upgrades.next(player, type);
            affordable.add(next != null && upgrades.canAfford(player, next.getCost()));
        }
        return affordable;
    }

    public List<SleighPayload.OrderView> pendingOrders(NewYearPlayer player) {
        return player.getCraftDelivery().getOrders().stream()
                .filter(order -> findGift(player, order.getGiftId()) == null)
                .map(order -> orderView(player, order))
                .toList();
    }

    private SleighPayload.OrderView orderView(NewYearPlayer player, CraftDeliveryState.Order order) {
        SleighPayload.OrderView data = new SleighPayload.OrderView();
        data.setId(order.getId());
        data.setGiftName(order.getDisplayName());
        data.setRarity(order.getRarity());
        data.setKind(order.getKind());
        data.setGiftModel(orders.giftModel(order));
        data.setToyModel(orders.toyModel(order));
        data.setToyName(order.getToyDisplayName());
        data.setToyKey(order.getToyName());
        data.setToyRarity(order.getToyRarity());
        data.setMinToyRarity(order.getMinToyRarity());
        data.setMinCondition(order.getMinCondition());
        data.setMinWeight(order.getMinWeight());
        data.setBonus(order.getBonus());
        data.setStarBonus(order.getStarBonus());
        Gift gift = findGift(player, order.getGiftId());
        if (gift != null) {
            data.setReady(true);
            data.setToyRarityMet(order.toyRarityMet(gift));
            data.setConditionMet(order.conditionMet(gift));
            data.setWeightMet(order.weightMet(gift));
            data.setPayout(delivery.reward(player, gift, order.bonusFor(gift), 1));
        }
        return data;
    }

    public boolean isFlying(UUID playerId) {
        return flights.containsKey(playerId);
    }

    /** Accepts a client move that stays near the sleigh and keeps it as the anchor. */
    public boolean acceptFlightMove(NewYearPlayer player, Location to) {
        Flight flight = flights.get(player.getId());
        if (flight == null) {
            return true;
        }
        double tolerance = flightTolerance(player);
        if (!to.getWorld().equals(flight.home.getWorld())
                || to.distanceSquared(position(flight, System.currentTimeMillis())) > tolerance * tolerance) {
            return false;
        }
        flight.anchor = to.clone();
        return true;
    }

    private double flightTolerance(NewYearPlayer player) {
        return FLIGHT_TOLERANCE + blocksPerSecond(player) * settings().getMaxLatencyMillis() / 1000.0;
    }

    public void hideFlyingPlayersFrom(Player viewer) {
        flights.forEach((id, flight) -> {
            Player target = Bukkit.getPlayer(id);
            if (target != null && !target.equals(viewer) && viewer.canSee(target)) {
                flight.hiddenFrom.add(viewer.getUniqueId());
                viewer.hidePlayer(plugin, target);
            }
        });
    }

    /** Resets the sleigh as for a new player; the fuel of a flight in progress is not refunded. */
    public void resetForRebirth(NewYearPlayer player) {
        Flight flight = flights.remove(player.getId());
        if (flight != null) {
            restorePlayer(player.getPlayer(), flight, true);
        }
        orders.disconnect(player.getId());
        player.setCraftDelivery(new CraftDeliveryState());
        send(player, null, false, "");
    }

    public void disconnect(NewYearPlayer player) {
        Flight flight = flights.remove(player.getId());
        if (flight != null) {
            refundUnusedFuel(player, flight);
            restorePlayer(player.getPlayer(), flight, true);
        }
        orders.disconnect(player.getId());
        idleStates.remove(player.getId());
        atSleigh.remove(player.getId());
    }

    private static final class Flight {

        final UUID id = UUID.randomUUID();
        final Location home;
        final String worldId;
        final boolean ordersMode;
        final boolean guideFlight;
        final List<Chimney> targets;
        final boolean wasFlying, allowedFlight;
        final long startedAt = System.currentTimeMillis();
        Location from, to;
        Location anchor;
        Location lastSafe;
        final Deque<Location> path = new ArrayDeque<>();
        final List<Location> history = new ArrayList<>();
        final Set<UUID> hiddenMarkers = new HashSet<>();
        final Set<UUID> hiddenFrom = new HashSet<>();
        long nextAnchorAt;
        double height, center;
        double reservedFuel;
        long phaseAt, duration;
        UUID attempt, giftId, orderId, lastOrderId;
        boolean window, returning;
        int deliveredOrders;
        Chimney target;
        String giftName = "", message = "";
        ModelDisplay giftModel;

        Flight(Player player, String worldId, boolean ordersMode, boolean guideFlight, List<Chimney> targets, Location home) {
            this.home = home.clone();
            this.history.add(home.clone());
            this.from = home.clone();
            this.to = home.clone();
            this.lastSafe = home.clone();
            this.anchor = player.getLocation().clone();
            this.wasFlying = player.isFlying();
            this.allowedFlight = player.getAllowFlight();
            this.worldId = worldId;
            this.ordersMode = ordersMode;
            this.guideFlight = guideFlight;
            this.targets = targets;
        }
    }
}

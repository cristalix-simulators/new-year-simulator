package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.santa.config.SantaPickupMode;
import dev.matswuuu.simulator.number.BigNumber;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import gg.cristalix.wada.component.soundplayer.data.SoundAttenuationType;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.santa.config.SantaEventConfig;
import dev.jhonnik.newyear.santa.config.SantaLocationDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
public final class SantaService {

    private final SimulatorWorldService worldService;
    private final NewYearPlayerService playerService;

    private final Map<String, SantaBag> bags = new LinkedHashMap<>();
    private final Map<String, SantaFlight> flights = new LinkedHashMap<>();
    private final Map<UUID, SantaDrop> drops = new LinkedHashMap<>();
    private final AtomicReference<SantaEventConfig> pendingConfig = new AtomicReference<>();

    private SantaEventConfig config;
    private long nextTargetUpdateAt;

    public SantaService(
            SimulatorWorldService worldService,
            NewYearPlayerService playerService,
            ConfigSupplier<SantaEventConfig> configSupplier
    ) {
        this.worldService = worldService;
        this.playerService = playerService;

        load(configSupplier.get());

        configSupplier.onReload(pendingConfig::set);
    }

    public Collection<SantaBag> getBags() {
        return List.copyOf(bags.values());
    }

    public SantaBag getBag(String worldId) {
        return bags.get(worldId);
    }

    public SantaBag requireUsableBag(NewYearPlayer player, String worldId) {
        applyPendingConfig();

        if (!config.isEnabled()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_EVENT_UNAVAILABLE);
        }

        if (player == null) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_PLAYER_UNAVAILABLE);
        }

        SantaBag bag = bags.get(worldId);

        if (bag == null) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_NO_BAG_HERE);
        }

        if (bag.getPhase() != SantaEventPhase.COLLECTING) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_BAG_ALREADY_FULL);
        }

        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_PLAYER_UNAVAILABLE);
        }

        Location location = bag.getLocation();

        if (!bukkitPlayer.getWorld().equals(location.getWorld())) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_OTHER_LOCATION);
        }

        double distance = bag.getConfig().getBag().getInteractionDistance();

        if (bukkitPlayer.getLocation().distanceSquared(location) > distance * distance) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_COME_CLOSER_BAG);
        }

        return bag;
    }

    public SantaDrop requirePickupDrop(NewYearPlayer player, UUID dropId) {
        return requirePickupDrop(player, dropId, false);
    }

    public SantaDrop requirePickupDrop(NewYearPlayer player, UUID dropId, boolean automatic) {
        applyPendingConfig();

        if (!config.isEnabled()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_EVENT_UNAVAILABLE);
        }

        if (player == null || dropId == null) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_GIFT_UNAVAILABLE);
        }

        SantaDrop drop = drops.get(dropId);

        if (drop == null) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_GIFT_TAKEN);
        }

        if (!drop.getOwnerId().equals(player.getId())) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_GIFT_FOR_OTHER);
        }

        long now = System.currentTimeMillis();

        if (drop.isExpired(now)) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_GIFT_GONE);
        }

        if (!drop.isLanded(now)) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_WAIT_LANDING);
        }

        if (!automatic && drop.getConfig().getPickupMode() != SantaPickupMode.RIGHT_CLICK) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_CANNOT_PICK_UP);
        }

        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline() || !player.isModsLoaded()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_PLAYER_UNAVAILABLE);
        }

        Location landing = drop.getLandingLocation();

        if (!bukkitPlayer.getWorld().equals(landing.getWorld())) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_OTHER_LOCATION);
        }

        double distance = drop.getConfig().getInteractionDistance();

        if (!automatic && bukkitPlayer.getLocation().distanceSquared(landing) > distance * distance) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_COME_CLOSER_GIFT);
        }

        return drop;
    }

    public void consumeDrop(SantaDrop drop) {

        if (!drops.remove(drop.getId(), drop)) {
            throw new IllegalStateException("Santa drop is no longer available: " + drop.getId());
        }
    }

    public SantaBag contribute(NewYearPlayer player, String worldId, UUID giftId) {
        contributeGifts(player, worldId, giftId == null ? List.of() : List.of(giftId));

        return bags.get(worldId);
    }

    public List<UUID> contributeGifts(NewYearPlayer player, String worldId, Collection<UUID> requestedIds) {
        SantaBag bag = requireUsableBag(player, worldId);

        if (requestedIds == null || requestedIds.isEmpty()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_SELECT_GIFTS);
        }

        Collection<Gift> inventoryGifts = player.getInventory().getItems(Gift.class);

        if (requestedIds.size() > inventoryGifts.size()) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_INVENTORY_CHANGED);
        }

        Set<UUID> ids = new LinkedHashSet<>(requestedIds);

        if (ids.contains(null)) {
            throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_INVALID_GIFT_LIST);
        }

        Map<UUID, Gift> available = new HashMap<>();

        for (Gift gift : inventoryGifts) {
            available.put(gift.getId(), gift);
        }

        for (UUID id : ids) {
            if (player.getCraftDelivery().isReserved(id)) {
                throw new MenuException(NewYearI18n.SANTA_RESERVED_GIFT);
            }
            if (!available.containsKey(id)) {
                throw new MenuException(NewYearI18n.SANTA_SANTA_SERVICE_GIFT_MISSING);
            }
        }

        List<UUID> accepted = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (UUID id : ids) {
            if (bag.getPhase() != SantaEventPhase.COLLECTING) {
                break;
            }

            Gift gift = available.get(id);
            playerService.takeItem(player, gift);
            int points = SantaBagContribution.points(bag.getConfig().getBag().getGiftWeights(), gift.getRarity());
            bag.addGift(points, now);
            accepted.add(id);
        }

        log.info(
                "Gifts added to Santa bag. playerId={}, worldId={}, acceptedCount={}, progress={}, target={}",
                player.getId(),
                worldId,
                accepted.size(),
                bag.getProgress(),
                bag.getTarget()
        );

        player.incrementStatistic("nye:santa-bag-gifts", new BigNumber(accepted.size()));
        return accepted;
    }

    public void tick() {
        applyPendingConfig();

        if (!config.isEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();

        refreshBagTargets(now);
        drops.values().removeIf(drop -> drop.isExpired(now));

        for (SantaBag bag : List.copyOf(bags.values())) {
            if (bag.getPhase() == SantaEventPhase.COLLECTING) {
                continue;
            }

            if (bag.getPhase() == SantaEventPhase.COOLDOWN) {
                if (now >= bag.getPhaseEndsAt()) {
                    resetBag(bag);
                }

                continue;
            }

            if (bag.getPhase() == SantaEventPhase.LAUNCHING) {
                if (now >= bag.getPhaseEndsAt()) {
                    bag.startFlight(now);

                    flights.put(bag.getWorldId(), new SantaFlight(bag, collectParticipants(bag), now));

                    Wada.get().getSoundPlayer().playWorld(Sound.builder()
                            .url(NewYearSound.GIFT_CONFETTI_BURST)
                            .location(bag.getLocation())
                            .volume(1.0f)
                            .category(SoundCategory.MASTER)
                            .build());

                    log.info("Santa flight started. worldId={}", bag.getWorldId());
                }

                continue;
            }

            if (now >= bag.getPhaseEndsAt()) {
                flights.remove(bag.getWorldId());
                bag.startCooldown(now);
                continue;
            }

            SantaFlight flight = flights.get(bag.getWorldId());

            if (flight == null) {
                throw new IllegalStateException("Missing Santa flight for world: " + bag.getWorldId());
            }

            flight.getArea().resetWorkBudget();
            flight.tick(now);

            if (flight.isDropDue(now)) {
                flight.scheduleNextDrop(now);
                dropGifts(flight, now);
            }
        }
    }

    private void refreshBagTargets(long now) {
        if (now < nextTargetUpdateAt) {
            return;
        }
        nextTargetUpdateAt = now + config.getBag().getTargetUpdateInterval().toMillis();

        for (SantaBag bag : bags.values()) {
            if (bag.getPhase() == SantaEventPhase.COLLECTING) {
                bag.updateTarget(calculateTarget(config, bag.getDefinition(), bag.getLocation().getWorld()), now);
            }
        }
    }

    private int calculateTarget(SantaEventConfig settings, SantaLocationDefinition definition, World world) {
        if (settings.getBag().getTargetPerPlayer() == 0) {
            return definition.getTarget();
        }

        int players = 0;
        for (Player bukkitPlayer : world.getPlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null && player.isModsLoaded()) {
                players++;
            }
        }

        return settings.getBag().calculateTarget(definition.getTarget(), players);
    }

    private void resetBag(SantaBag previous) {
        SantaLocationDefinition definition = config.getLocations().stream()
                .filter(location -> previous.getWorldId().equals(location.getWorldId()))
                .findFirst()
                .orElse(null);

        if (definition == null) {
            bags.remove(previous.getWorldId());
            return;
        }

        bags.put(previous.getWorldId(), createBag(config, definition));
    }

    private void applyPendingConfig() {
        SantaEventConfig updated = pendingConfig.getAndSet(null);

        if (updated == null) {
            return;
        }

        try {
            load(updated);
        } catch (RuntimeException error) {
            log.error("Failed to reload Santa configuration.", error);
        }
    }

    private void load(SantaEventConfig updated) {
        if (!updated.isEnabled()) {
            config = updated;
            bags.clear();
            flights.clear();
            drops.clear();
            return;
        }

        Map<String, SantaBag> loaded = new LinkedHashMap<>();

        for (SantaLocationDefinition definition : updated.getLocations()) {
            String worldId = definition.getWorldId();

            if (loaded.containsKey(worldId)) {
                throw new IllegalStateException("Duplicate Santa worldId: " + worldId);
            }

            if (!updated.getRewardPools().containsKey(definition.getRewardPool())) {
                throw new IllegalStateException("Unknown Santa reward pool: " + definition.getRewardPool());
            }

            loaded.put(worldId, createBag(updated, definition));
        }

        long now = System.currentTimeMillis();

        for (Map.Entry<String, SantaBag> entry : loaded.entrySet()) {
            SantaBag previous = bags.get(entry.getKey());

            if (previous == null) {
                continue;
            }

            if (previous.getPhase() == SantaEventPhase.COLLECTING) {
                entry.getValue().restoreProgress(previous.getProgress(), now);
            } else {
                entry.setValue(previous);
            }
        }

        config = updated;
        nextTargetUpdateAt = now + updated.getBag().getTargetUpdateInterval().toMillis();
        bags.clear();
        bags.putAll(loaded);

        flights.keySet().removeIf(worldId -> !bags.containsKey(worldId));
        drops.values().removeIf(drop -> !bags.containsKey(drop.getWorldId()));

        log.info(
                "Santa configuration loaded. enabled={}, bagCount={}",
                config.isEnabled(),
                bags.size()
        );
    }

    private SantaBag createBag(SantaEventConfig config, SantaLocationDefinition definition) {
        var map = worldService.requireWorld(definition.getWorldId()).getMap();

        Location location = map.requirePoint(definition.getBagPoint()).getAdjustedLocation();

        var area = definition.getFlightArea();

        Location first = map.requirePoint(area.getFirstCornerPoint()).getAdjustedLocation();

        Location second = map.requirePoint(area.getSecondCornerPoint()).getAdjustedLocation();

        World world = location.getWorld();

        if (world == null || !world.equals(first.getWorld()) || !world.equals(second.getWorld())) {
            throw new IllegalStateException(
                    "Santa points must belong to the same world: "
                            + definition.getWorldId()
            );
        }

        double width = Math.abs(first.getX() - second.getX());
        double depth = Math.abs(first.getZ() - second.getZ());

        if (!Double.isFinite(width) || !Double.isFinite(depth) || width < 1 || depth < 1) {
            throw new IllegalStateException(
                    "Invalid Santa flight area: " + definition.getWorldId()
            );
        }

        if (Math.hypot(width, depth) <= config.getFlight().getMinTargetDistance()) {
            throw new IllegalStateException(
                    "Santa flight area is too small: " + definition.getWorldId()
            );
        }

        if (area.getMinGroundY() < 0
                || area.getMaxGroundY() < area.getMinGroundY()
                || area.getMaxGroundY() >= world.getMaxHeight()) {
            throw new IllegalStateException("Invalid Santa ground height range: " + definition.getWorldId());
        }

        int target = calculateTarget(config, definition, world);
        return new SantaBag(config, definition, location, first, second, target);
    }

    private Set<UUID> collectParticipants(SantaBag bag) {
        Set<UUID> participants = new HashSet<>();
        World world = bag.getLocation().getWorld();

        for (Player bukkitPlayer : world.getPlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null && player.isModsLoaded()) {
                participants.add(player.getId());
            }
        }

        return participants;
    }

    private void dropGifts(SantaFlight flight, long now) {
        SantaBag bag = flight.getBag();
        Location start = flight.getPosition();
        var settings = bag.getConfig().getDrops();

        Location landing = null;

        for (int i = 0; i < settings.getLandingSelectionAttempts() && flight.getArea().hasWorkBudget(); i++) {
            double radius = settings.getHorizontalScatter() * Math.sqrt(ThreadLocalRandom.current().nextDouble());

            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);

            Location candidate = flight.getArea().findLanding(
                    start.getX() + Math.cos(angle) * radius,
                    start.getZ() + Math.sin(angle) * radius
            );

            if (candidate == null
                    || candidate.getY() >= start.getY()
                    || !flight.getArea().isFallClear(start, candidate)) {
                continue;
            }

            landing = candidate;
            break;
        }

        if (landing == null) {
            return;
        }

        for (UUID playerId : flight.getParticipants()) {
            Player bukkitPlayer = Bukkit.getPlayer(playerId);

            if (bukkitPlayer == null
                    || !bukkitPlayer.isOnline()
                    || !bukkitPlayer.getWorld().equals(start.getWorld())
                    || !flight.canReceiveDrop(playerId)) {
                continue;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null || !player.isModsLoaded()) {
                continue;
            }

            SantaDrop drop = new SantaDrop(
                    playerId,
                    bag,
                    start,
                    landing,
                    now
            );

            drops.put(drop.getId(), drop);
            flight.recordDrop(playerId);
            Wada.get().getSoundPlayer().play(Sound.builder()
                    .url(NewYearSound.SANTA_GIFT_FALL)
                    .location(start)
                    .attenuation(SoundAttenuationType.LINEAR)
                    .volume(0.7f)
                    .skipIfAlreadyPlaying(false)
                    .category(SoundCategory.MASTER)
                    .build(), bukkitPlayer);
        }
    }

    public Collection<SantaFlight> getFlights() {
        return List.copyOf(flights.values());
    }

    public Collection<SantaDrop> getDrops() {
        return List.copyOf(drops.values());
    }

    public SantaDrop getDrop(UUID dropId) {
        return drops.get(dropId);
    }

}

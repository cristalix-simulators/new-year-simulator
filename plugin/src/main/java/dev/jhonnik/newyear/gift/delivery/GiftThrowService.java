package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.config.GiftThrowDefinition;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.*;

public final class GiftThrowService {

    private static final int MAX_CHARGE_HOLD_TICKS = 600;
    private static final int REMEMBERED_ATTEMPTS = 64;

    private final GiftSelectionService selectionService;
    private final GiftDeliveryService deliveryService;
    private final ChimneyMarkerService markerService;
    private final GiftThrowCollisionService collisionService;
    private final DayNightService dayNightService;
    private final GiftDeliveryHitService hitService;
    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final MessageService messageService;
    private final GuideGiftService guideGiftService;
    private final GiftVisualService visualService;

    private final Map<UUID, Session> sessions = new HashMap<>();

    private long currentTick;
    private long observedNight = -1;

    public GiftThrowService(
            GiftSelectionService selectionService,
            GiftDeliveryService deliveryService,
            ChimneyMarkerService markerService,
            GiftThrowCollisionService collisionService,
            DayNightService dayNightService,
            GiftDeliveryHitService hitService,
            ConfigSupplier<GiftDeliveryConfig> config,
            MessageService messageService,
            GuideGiftService guideGiftService
    ) {
        this.selectionService = selectionService;
        this.deliveryService = deliveryService;
        this.markerService = markerService;
        this.collisionService = collisionService;
        this.dayNightService = dayNightService;
        this.hitService = hitService;
        this.config = config;
        this.messageService = messageService;
        this.guideGiftService = guideGiftService;
        this.visualService = new GiftVisualService(messageService, this::visualState);
    }

    public void handle(NewYearPlayer player, GiftThrowInputPayload request) {
        syncNight();

        if (request == null || request.getAttemptId() == null || request.getAction() == null) {
            return;
        }

        Session session = sessions.computeIfAbsent(player.getId(), ignored -> new Session());

        switch (request.getAction()) {
            case START -> start(player, session, request.getAttemptId());

            case RELEASE -> release(player, session, request.getAttemptId());

            case CANCEL -> {
                if (session.charge != null && session.charge.attemptId().equals(request.getAttemptId())) {
                    cancelCharge(player, session);
                }
            }
        }
    }

    private void start(NewYearPlayer player, Session session, UUID attemptId) {
        if (!session.seenAttempts.add(attemptId)) {
            return;
        }

        if (session.seenAttempts.size() > REMEMBERED_ATTEMPTS) {
            UUID oldest = session.seenAttempts.iterator().next();
            session.seenAttempts.remove(oldest);
        }

        if (session.charge != null || session.flight != null) {
            reject(player, attemptId, NewYearI18n.GIFT_GIFT_THROW_SERVICE_PREVIOUS_THROW);
            return;
        }

        Gift gift = selectionService.getSelectedGift(player);
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || gift == null || hitService.getTargets(player).isEmpty()) {
            reject(player, attemptId, NewYearI18n.GIFT_GIFT_THROW_SERVICE_SELECT_GIFT_AND_DELIVERY);
            return;
        }

        if (!isThrowAllowed(player, gift.getId())) {
            reject(player, attemptId, NewYearI18n.GIFT_GIFT_THROW_SERVICE_NIGHT_ONLY);
            return;
        }

        GiftThrowDefinition definition = config.get().getThrowing();

        Snapshot snapshot = new Snapshot(
                new GiftThrowSettings(
                        definition.getChargeTicks(),
                        definition.getMinSpeed(),
                        definition.getMaxSpeed(),
                        definition.getGravity(),
                        definition.getMaxFlightTicks()
                ),
                definition.getHitRadius(),
                definition.getPerfectRadius(),
                definition.getComboBonusPerHit(),
                definition.getMaxCombo()
        );

        session.charge = new Charge(
                attemptId,
                gift.getId(),
                bukkitPlayer.getWorld().getUID(),
                currentTick,
                snapshot
        );

        sendChargingState(player, session.charge, gift);
        visualService.sync();
    }

    private void sendChargingState(NewYearPlayer player, Charge charge, Gift gift) {
        Snapshot snapshot = charge.snapshot();

        sendState(
                player,
                charge.attemptId(),
                GiftThrowStatePayload.State.CHARGING,
                "",
                gift,
                snapshot.settings(),
                null,
                hitService.getPreviewTargets(
                        player,
                        gift,
                        snapshot.hitRadius(),
                        snapshot.perfectRadius()
                )
        );
    }

    private void release(NewYearPlayer player, Session session, UUID attemptId) {
        Charge charge = session.charge;

        if (charge == null || !charge.attemptId().equals(attemptId)) {
            return;
        }

        Gift gift = selectionService.getSelectedGift(player);
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null
                || gift == null
                || !isThrowAllowed(player, gift.getId())
                || !charge.giftId().equals(gift.getId())
                || !charge.worldId().equals(bukkitPlayer.getWorld().getUID())) {
            cancelCharge(player, session);
            return;
        }

        Snapshot snapshot = charge.snapshot();
        GiftThrowSettings settings = snapshot.settings();

        double heldTicks = currentTick - charge.startedTick();

        double power = GiftThrowMath.charge(heldTicks, settings.getChargeTicks());

        double speed = GiftThrowMath.speed(power, settings.getMinSpeed(), settings.getMaxSpeed());

        Location origin = bukkitPlayer.getEyeLocation();
        Vector direction = origin.getDirection();

        double[] components = GiftThrowMath.launchVelocity(
                direction.getX(),
                direction.getY(),
                direction.getZ(),
                speed
        );

        Vector velocity = new Vector(
                components[0],
                components[1],
                components[2]
        );

        GiftFlight flight = new GiftFlight(
                attemptId,
                gift.getId(),
                origin,
                velocity,
                settings,
                snapshot.hitRadius(),
                snapshot.perfectRadius()
        );

        session.charge = null;
        session.flight = flight;
        session.flightSnapshot = snapshot;
        session.flightPower = power;

        sendState(
                player,
                attemptId,
                GiftThrowStatePayload.State.FLYING,
                "",
                gift,
                settings,
                flight,
                null
        );
        visualService.sync();
    }

    public void tick() {
        currentTick++;
        syncNight();

        for (UUID playerId : sessions.keySet().toArray(new UUID[0])) {
            Player bukkitPlayer = Bukkit.getPlayer(playerId);

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                destroy(playerId);
                continue;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null) {
                destroy(playerId);
                continue;
            }

            Session session = sessions.get(playerId);

            if (session.charge != null) {
                Charge charge = session.charge;
                Gift gift = selectionService.getSelectedGift(player);

                if (currentTick - charge.startedTick() >= MAX_CHARGE_HOLD_TICKS
                        || gift == null
                        || !charge.giftId().equals(gift.getId())
                        || !charge.worldId().equals(bukkitPlayer.getWorld().getUID())) {
                    cancelCharge(player, session);
                } else if (currentTick % 5 == 0) {
                    sendChargingState(player, charge, gift);
                }
            }

            if (session.flight != null) {
                tickFlight(player, session);
            }
        }
        if (currentTick % 2 == 0) {
            visualService.sync();
        }
    }

    private void tickFlight(NewYearPlayer player, Session session) {
        GiftFlight flight = session.flight;
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null
                || !isThrowAllowed(player, flight.getGiftId())
                || !flight.getWorldId().equals(bukkitPlayer.getWorld().getUID())
                || findGift(player, flight.getGiftId()) == null) {
            finish(
                    player,
                    session,
                    GiftThrowResultPayload.Result.CANCELLED,
                    flight.getAgeTicks(),
                    ""
            );
            return;
        }

        double fromTicks = flight.getAgeTicks();

        double toTicks = Math.min(fromTicks + 1.0, flight.getMaxFlightTicks());

        GiftDeliveryHitService.Hit hit = hitService.findFirstHit(
                player,
                flight,
                fromTicks,
                toTicks
        );

        double checkedUntil = hit == null ? toTicks : hit.ticks();

        GiftThrowCollisionService.Collision collision =
                collisionService.findCollision(
                        bukkitPlayer.getWorld(),
                        flight,
                        fromTicks,
                        checkedUntil
                );

        boolean blockedBeforeTarget = collision != null && (hit == null || collision.ticks() < hit.ticks() - 0.0001);

        if (blockedBeforeTarget) {
            finish(
                    player,
                    session,
                    GiftThrowResultPayload.Result.MISS,
                    collision.ticks(),
                    ""
            );
            return;
        }

        if (hit != null) {
            Snapshot snapshot = session.flightSnapshot;

            int nextCombo = Math.min(session.combo + (hit.perfect() ? 1 : 0), snapshot.maxCombo());

            double comboBonus = nextCombo * snapshot.comboBonusPerHit();

            DeliveryResult result = deliveryService.completeThrow(
                    player,
                    hit.target().chimney(),
                    flight.getGiftId(),
                    comboBonus,
                    hit.target().orderId()
            );

            if (!result.success()) {
                finish(
                        player,
                        session,
                        GiftThrowResultPayload.Result.MISS,
                        hit.ticks(),
                        ""
                );
                return;
            }

            session.combo = nextCombo;

            Gift selected = selectionService.getSelectedGift(player);

            if (selected != null && selected.getId().equals(flight.getGiftId())) {
                selectionService.clear(player);
            }

            markerService.syncPlayer(player);

            finish(
                    player,
                    session,
                    hit.perfect() ? GiftThrowResultPayload.Result.PERFECT : GiftThrowResultPayload.Result.HIT,
                    hit.ticks(),
                    result.reward().getFormatted()
            );
            return;
        }

        flight.advance();

        if (flight.isExpired()) {
            finish(
                    player,
                    session,
                    GiftThrowResultPayload.Result.MISS,
                    flight.getAgeTicks(),
                    ""
            );
        }
    }

    private void finish(
            NewYearPlayer player,
            Session session,
            GiftThrowResultPayload.Result result,
            double ticks,
            String reward
    ) {
        GiftFlight flight = session.flight;
        Snapshot snapshot = session.flightSnapshot;

        session.flight = null;
        session.flightSnapshot = null;

        if (result == GiftThrowResultPayload.Result.MISS) {
            session.combo = 0;
        }

        messageService.send(
                player.getPlayer(),
                GiftThrowResultPayload.CHANNEL,
                new GiftThrowResultPayload(
                        flight.getAttemptId(),
                        result,
                        session.combo,
                        session.combo * snapshot.comboBonusPerHit(),
                        reward,
                        flight.xAt(ticks),
                        flight.yAt(ticks),
                        flight.zAt(ticks)
                )
        );
        visualService.sync();
    }

    private void cancelCharge(NewYearPlayer player, Session session) {
        Charge charge = session.charge;
        session.charge = null;

        if (charge != null) {
            sendState(
                    player,
                    charge.attemptId(),
                    GiftThrowStatePayload.State.CANCELLED,
                    "",
                    null,
                    null,
                    null,
                    null
            );
        }
    }

    private void syncNight() {
        long night = dayNightService.isNight() ? dayNightService.getNightSequence() : -1;

        if (observedNight == night) {
            return;
        }

        observedNight = night;

        Iterator<Map.Entry<UUID, Session>> iterator = sessions.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, Session> entry = iterator.next();
            Player bukkitPlayer = Bukkit.getPlayer(entry.getKey());

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                iterator.remove();
                continue;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null) {
                iterator.remove();
                continue;
            }

            Session session = entry.getValue();

            UUID giftId = session.flight != null
                    ? session.flight.getGiftId() : session.charge != null
                    ? session.charge.giftId() : null;

            if (giftId != null && guideGiftService.canDeliverAnytime(player, giftId)) {
                continue;
            }

            session.combo = 0;
            cancelCharge(player, session);

            if (session.flight != null) {
                finish(
                        player,
                        session,
                        GiftThrowResultPayload.Result.CANCELLED,
                        session.flight.getAgeTicks(),
                        ""
                );
            }

            iterator.remove();
        }
    }

    private Gift findGift(NewYearPlayer player, UUID giftId) {
        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> giftId.equals(gift.getId()))
                .findFirst()
                .orElse(null);
    }

    private GiftVisualPayload.View visualState(NewYearPlayer player) {
        if (player.getPlayer() == null || player.getPlayer().isDead()) {
            return null;
        }
        Session session = sessions.get(player.getId());
        GiftFlight flight = session == null ? null : session.flight;
        if (flight != null && !flight.getWorldId().equals(player.getPlayer().getWorld().getUID())) return null;
        Gift gift = flight == null ? selectionService.getSelectedGift(player) : findGift(player, flight.getGiftId());
        if (gift == null || !isThrowAllowed(player, gift.getId()) || gift.getDisplay() == null || !gift.getDisplay().isValid()) {
            return null;
        }
        GiftVisualPayload.View view = new GiftVisualPayload.View();
        view.setPlayerId(player.getId());
        view.setEntityId(player.getPlayer().getEntityId());
        view.setDisplay(gift.getDisplay().copy());
        if (flight != null) {
            view.setAttemptId(flight.getAttemptId());
            view.setFlightTicks(flight.getAgeTicks());
            view.setSettings(session.flightSnapshot.settings());
            view.setPower(session.flightPower);
            view.setX(flight.getOriginX());
            view.setY(flight.getOriginY());
            view.setZ(flight.getOriginZ());
            view.setVelocityX(flight.getVelocityX());
            view.setVelocityY(flight.getVelocityY());
            view.setVelocityZ(flight.getVelocityZ());
        } else if (session != null && session.charge != null) {
            Charge charge = session.charge;
            view.setSettings(charge.snapshot().settings());
            view.setCharge(GiftThrowMath.charge(currentTick - charge.startedTick(), charge.snapshot().settings().getChargeTicks()));
        }
        return view;
    }

    private boolean isThrowAllowed(NewYearPlayer player, UUID giftId) {
        if (player.getCraftDelivery().isReserved(giftId)) return false;
        if (config.get().getSleigh().isEnabled()) return false;
        return dayNightService.isNight() || guideGiftService.canDeliverAnytime(player, giftId);
    }

    private void reject(NewYearPlayer player, UUID attemptId, String message) {
        sendState(
                player,
                attemptId,
                GiftThrowStatePayload.State.REJECTED,
                message,
                null,
                null,
                null,
                null
        );
    }

    private void sendState(
            NewYearPlayer player,
            UUID attemptId,
            GiftThrowStatePayload.State state,
            String message,
            Gift gift,
            GiftThrowSettings settings,
            GiftFlight flight,
            List<GiftThrowTarget> targets
    ) {
        GiftThrowStatePayload payload = new GiftThrowStatePayload();

        payload.setAttemptId(attemptId);
        payload.setState(state);
        payload.setMessage(message);
        payload.setGift(gift);
        payload.setSettings(settings);
        payload.setTargets(targets == null ? List.of() : targets);

        if (flight != null) {
            payload.setX(flight.getOriginX());
            payload.setY(flight.getOriginY());
            payload.setZ(flight.getOriginZ());

            payload.setVelocityX(flight.getVelocityX());
            payload.setVelocityY(flight.getVelocityY());
            payload.setVelocityZ(flight.getVelocityZ());
        }

        messageService.send(
                player.getPlayer(),
                GiftThrowStatePayload.CHANNEL,
                payload
        );
    }

    public void destroy(UUID playerId) {
        sessions.remove(playerId);
    }

    private static final class Session {
        private final Set<UUID> seenAttempts = new LinkedHashSet<>();

        private int combo;
        private Charge charge;
        private GiftFlight flight;
        private Snapshot flightSnapshot;
        private double flightPower;
    }

    private record Charge(
            UUID attemptId,
            UUID giftId,
            UUID worldId,
            long startedTick,
            Snapshot snapshot
    ) {
    }

    private record Snapshot(
            GiftThrowSettings settings,
            double hitRadius,
            double perfectRadius,
            double comboBonusPerHit,
            int maxCombo
    ) {
    }
}

package dev.jhonnik.newyear.gift.delivery.order;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.config.GiftOrderDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

public class GiftOrderService {

    @Setter
    private KeyBinding ordersKeyBinding;

    private final DayNightService dayNightService;
    private final SimulatorWorldService worldService;
    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final MessageService messageService;
    private final GiftOrderCatalog catalog;

    private final Function<NewYearPlayer, List<Chimney>> orderTargetsProvider;

    private Map<UUID, Session> sessions = new HashMap<>();

    public GiftOrderService(
            DayNightService dayNightService,
            SimulatorWorldService worldService,
            Function<NewYearPlayer, List<Chimney>> orderTargetsProvider,
            ConfigSupplier<GiftDeliveryConfig> config,
            MessageService messageService,
            GiftOrderCatalog catalog
    ) {
        this.dayNightService = dayNightService;
        this.worldService = worldService;
        this.orderTargetsProvider = orderTargetsProvider;
        this.config = config;
        this.messageService = messageService;
        this.catalog = catalog;
    }

    public void tick() {
        sessions.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                refresh(player);
            }
        }
    }

    public GiftOrder getActive(NewYearPlayer player) {
        Session session = refresh(player);
        return session == null ? null : session.order;
    }

    public void complete(NewYearPlayer player, GiftOrder order, BigNumber reward, BigNumber extraReward) {
        Session session = sessions.get(player.getId());

        if (session == null || session.order != order) {
            return;
        }

        session.order = null;
        scheduleNext(session, System.currentTimeMillis());

        NotificationService.send(
                player,
                NewYearI18n.GIFT_GIFT_ORDER_SERVICE_ORDER_COMPLETED_BONUS,
                extraReward.getFormatted()
        );
    }

    public void destroy(UUID playerId) {
        sessions.remove(playerId);
    }

    private Session refresh(NewYearPlayer player) {
        if (config.get().getSleigh().isEnabled()) {
            sessions.remove(player.getId());
            return null;
        }
        String worldId = getEligibleWorldId(player);

        if (worldId == null) {
            cancel(player);
            return null;
        }

        long now = System.currentTimeMillis();
        long nightSequence = dayNightService.getNightSequence();

        Session session = sessions.get(player.getId());

        if (session == null || session.nightSequence != nightSequence || !session.worldId.equals(worldId)) {
            cancel(player);

            session = new Session(worldId, nightSequence);
            scheduleNext(session, now);
            sessions.put(player.getId(), session);
        }

        if (session.order != null && session.order.isExpired(now)) {

            session.order = null;
            scheduleNext(session, now);
        }

        if (session.order == null && now >= session.nextOrderAtMillis) {
            createOrder(player, session, now);
        }

        return session;
    }

    private void createOrder(NewYearPlayer player, Session session, long now) {
        Gift gift = catalog.choose(player);
        if (gift == null) {
            scheduleNext(session, now);
            return;
        }

        GiftOrderDefinition settings = config.get().getOrders();

        List<Chimney> targets = orderTargetsProvider.apply(player);

        if (targets.isEmpty()) {
            scheduleNext(session, now);
            return;
        }

        Chimney target = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));

        GiftOrder order = new GiftOrder(
                target,
                gift,
                now,
                settings.getDurationSeconds(),
                settings.getMinBonus(),
                settings.getMaxBonus()
        );

        session.order = order;

        String message = NotificationService.format(
                NewYearI18n.GIFT_NEW_ORDER_NOTIFICATION,
                order.getGiftDisplayName(),
                SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, order.getGiftRarity().getTextColor(), order.getGiftRarity().getDisplayName()),
                order.getGiftLevel(),
                settings.getDurationSeconds(),
                Math.round(order.getMaxBonus() * 100.0)
        );
        int keyCode = Wada.get().getKeyBindingManager()
                .getPlayerKey(player.getPlayer(), ordersKeyBinding);
        messageService.send(player.getPlayer(), OrderNotificationPayload.CHANNEL,
                new OrderNotificationPayload(message, keyCode));
    }

    public String getReservedChimneyId(NewYearPlayer player, String worldId) {
        Session session = sessions.get(player.getId());

        if (session == null
                || session.order == null
                || !session.worldId.equals(worldId)
                || session.order.isExpired(System.currentTimeMillis())
                || !dayNightService.isNight()
                || session.nightSequence != dayNightService.getNightSequence()) {
            return null;
        }

        return session.order.getChimney().id();
    }

    private String getEligibleWorldId(NewYearPlayer player) {
        if (!config.get().getOrders().isEnabled() || !dayNightService.isNight()) {
            return null;
        }

        Player bukkitPlayer = player.getPlayer();
        SimulatorWorld world = player.getCurrentWorld();

        if (bukkitPlayer == null
                || !bukkitPlayer.isOnline()
                || world == null
                || !bukkitPlayer.getWorld().equals(world.getMap().getWorld())
                || !worldService.isAvailable(player, world)
        ) {
            return null;
        }

        boolean hasDelivery = config.get().getChimneys().stream()
                .anyMatch(chimney -> world.getId().equals(chimney.getWorldId()));

        return hasDelivery ? world.getId() : null;
    }

    private void scheduleNext(Session session, long now) {
        GiftOrderDefinition settings = config.get().getOrders();
        long delaySeconds = ThreadLocalRandom.current().nextLong(
                settings.getMinIntervalSeconds(),
                (long) settings.getMaxIntervalSeconds() + 1
        );

        session.nextOrderAtMillis = now + delaySeconds * 1000;
    }

    private void cancel(NewYearPlayer player) {
        sessions.remove(player.getId());
    }

    public void onQuit(NewYearPlayer player) {
        cancel(player);
    }

    private static final class Session {

        private final String worldId;
        private final long nightSequence;

        private long nextOrderAtMillis;
        private GiftOrder order;

        private Session(String worldId, long nightSequence) {
            this.worldId = worldId;
            this.nightSequence = nightSequence;
        }
    }
}

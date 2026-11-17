package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrder;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public final class ChimneyMarkerService {

    private final GiftDeliveryService deliveryService;
    private final GiftOrderService orderService;
    @Setter
    private Function<NewYearPlayer, Chimney> targetProvider;

    private final Map<UUID, Map<String, MarkerState>> worldMarkersByPlayer = new HashMap<>();

    public ChimneyMarkerService(
            GiftDeliveryService deliveryService,
            ConfigSupplier<GiftDeliveryConfig> config,
            GiftOrderService orderService
    ) {
        this.deliveryService = deliveryService;
        this.orderService = orderService;
        this.targetProvider = deliveryService::getTarget;

        config.onReload(ignored -> reloadMarkers());
    }

    public void tick() {
        deliveryService.tick();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                syncPlayer(player);
            }
        }

        worldMarkersByPlayer.keySet().removeIf(
                playerId -> Bukkit.getPlayer(playerId) == null
        );
    }

    public void syncPlayer(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        Chimney normal = targetProvider.apply(player);
        GiftOrder order = orderService.getActive(player);

        Chimney urgent = order == null
                ? null
                : deliveryService.resolveThrowTarget(
                player,
                order.getChimney().id(),
                order.getId()
        );

        syncWorldMarker(player, "normal", normal, null);
        syncWorldMarker(player, "urgent", urgent, order);
    }

    private void syncWorldMarker(NewYearPlayer player, String role, Chimney chimney, GiftOrder order) {
        UUID playerId = player.getId();
        Player bukkitPlayer = player.getPlayer();

        if (chimney == null) {
            removeWorldMarker(playerId, role, bukkitPlayer);
            return;
        }

        String targetKey = key(chimney) + "\u0000" + (order == null ? "normal" : order.getId());

        Map<String, MarkerState> markers = worldMarkersByPlayer.computeIfAbsent(playerId, ignored -> new HashMap<>());

        MarkerState previous = markers.get(role);

        if (previous != null && previous.targetKey().equals(targetKey)) {
            return;
        }

        if (previous != null) {
            Wada.get().getWorldMarkerManager()
                    .remove(previous.marker(), bukkitPlayer);
        }

        WorldMarker marker = WorldMarker.builder()
                .key("newyear:gift-delivery:" + role)
                .location(chimney.location().clone().add(
                        0,
                        chimney.markerOffsetY(),
                        0
                ))
                .ownerName(order == null
                        ? NewYearI18n.GIFT_CHIMNEY_MARKER_SERVICE_GIFT_DELIVERY
                        : SimulatorI18n.of(NewYearI18n.GIFT_CHIMNEY_MARKER_SERVICE_URGENT_ORDER, order.getGiftDisplayName()))
                .color(order == null ? Palette.GREEN : Palette.YELLOW)
                .build();

        Wada.get().getWorldMarkerManager().show(marker, bukkitPlayer);
        markers.put(role, new MarkerState(targetKey, marker));
    }

    private void removeWorldMarker(UUID playerId, String role, Player player) {
        Map<String, MarkerState> markers = worldMarkersByPlayer.get(playerId);

        if (markers == null) {
            return;
        }

        MarkerState removed = markers.remove(role);

        if (removed != null && player != null) {
            Wada.get().getWorldMarkerManager().remove(removed.marker(), player);
        }

        if (markers.isEmpty()) {
            worldMarkersByPlayer.remove(playerId);
        }
    }

    private void reloadMarkers() {
        for (UUID playerId : new ArrayList<>(worldMarkersByPlayer.keySet())) {
            Player player = Bukkit.getPlayer(playerId);

            removeWorldMarker(playerId, "normal", player);
            removeWorldMarker(playerId, "urgent", player);
        }
    }

    private static String key(Chimney chimney) {
        return chimney.worldId() + "\u0000" + chimney.id();
    }

    private record MarkerState(String targetKey, WorldMarker marker) {
    }
}

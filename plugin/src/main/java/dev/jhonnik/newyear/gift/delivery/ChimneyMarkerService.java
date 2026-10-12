package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.ChimneyMarkerObject;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrder;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ChimneyMarkerService {

    private final GiftDeliveryService deliveryService;
    private final VisualObjectService visualObjectService;
    private final GiftOrderService orderService;

    private final Map<String, ChimneyMarkerObject> markersByKey = new HashMap<>();

    private final Map<UUID, Set<ChimneyMarkerObject>> visibleByPlayer = new HashMap<>();

    private final Map<UUID, Map<String, MarkerState>> worldMarkersByPlayer = new HashMap<>();

    public ChimneyMarkerService(
            GiftDeliveryService deliveryService,
            VisualObjectService visualObjectService,
            ConfigSupplier<GiftDeliveryConfig> config,
            GiftOrderService orderService
    ) {
        this.deliveryService = deliveryService;
        this.visualObjectService = visualObjectService;
        this.orderService = orderService;

        registerMarkers();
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

        visibleByPlayer.entrySet().removeIf(entry -> {
            UUID playerId = entry.getKey();

            if (Bukkit.getPlayer(playerId) != null) {
                return false;
            }

            for (ChimneyMarkerObject marker : entry.getValue()) {
                marker.getWhoCanView().remove(playerId);
                marker.getViewers().remove(playerId);
            }

            return true;
        });

        worldMarkersByPlayer.keySet().removeIf(playerId -> Bukkit.getPlayer(playerId) == null);
    }

    public void syncPlayer(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        Chimney normal = deliveryService.getTarget(player);
        GiftOrder order = orderService.getActive(player);

        Chimney urgent = order == null
                ? null
                : deliveryService.resolveThrowTarget(player, order.getChimney().id(), order.getId());

        syncWorldMarker(player, "normal", normal, null);
        syncWorldMarker(player, "urgent", urgent, order);

        Set<ChimneyMarkerObject> desired = new HashSet<>();

        addVisualMarker(desired, normal);
        addVisualMarker(desired, urgent);

        Set<ChimneyMarkerObject> previous = visibleByPlayer.getOrDefault(player.getId(), Set.of());

        for (ChimneyMarkerObject marker : previous) {
            if (!desired.contains(marker)) {
                visualObjectService.removeViewers(player, marker);
                marker.getWhoCanView().remove(player.getId());
            }
        }

        for (ChimneyMarkerObject marker : desired) {
            marker.getWhoCanView().add(player.getId());

            if (!marker.isViewing(player.getId())) {
                visualObjectService.addViewers(player, marker);
            }
        }

        if (desired.isEmpty()) {
            visibleByPlayer.remove(player.getId());
        } else {
            visibleByPlayer.put(player.getId(), desired);
        }
    }

    private void addVisualMarker(Set<ChimneyMarkerObject> markers, Chimney chimney) {
        if (chimney == null) {
            return;
        }

        ChimneyMarkerObject marker = markersByKey.get(key(chimney));

        if (marker != null) {
            markers.add(marker);
        }
    }

    private void syncWorldMarker(
            NewYearPlayer player,
            String role,
            Chimney chimney,
            GiftOrder order
    ) {
        UUID playerId = player.getId();
        Player bukkitPlayer = player.getPlayer();

        if (chimney == null) {
            removeWorldMarker(playerId, role, bukkitPlayer);
            return;
        }

        String targetKey = key(chimney) + "\u0000" + (order == null ? "normal" : order.getId());

        Map<String, MarkerState> markers =
                worldMarkersByPlayer.computeIfAbsent(playerId, ignored -> new HashMap<>());

        MarkerState previous = markers.get(role);

        if (previous != null && previous.targetKey().equals(targetKey)) {
            return;
        }

        if (previous != null) {
            Wada.get().getWorldMarkerManager().remove(previous.marker(), bukkitPlayer);
        }

        WorldMarker marker = WorldMarker.builder()
                .key("newyear:gift-delivery:" + role)
                .location(
                        chimney.location().clone().add(
                                0,
                                chimney.markerOffsetY(),
                                0
                        )
                )
                .ownerName(
                        order == null ? "Доставка подарка" : "Срочный заказ: " + order.getGiftDisplayName()
                )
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

        if (!markersByKey.isEmpty()) {
            visualObjectService.removeVisualObjects(new ArrayList<>(markersByKey.values()));
        }

        markersByKey.clear();
        visibleByPlayer.clear();

        registerMarkers();
    }

    private void registerMarkers() {
        List<ChimneyMarkerObject> markers = new ArrayList<>();

        for (Chimney chimney : deliveryService.getChimneys()) {
            ChimneyMarkerObject marker = new ChimneyMarkerObject(chimney);

            markersByKey.put(key(chimney), marker);
            markers.add(marker);
        }

        visualObjectService.addVisualObjects(markers);
    }

    private static String key(Chimney chimney) {
        return chimney.worldId() + "\u0000" + chimney.id();
    }

    private record MarkerState(String targetKey, WorldMarker marker) {
    }
}
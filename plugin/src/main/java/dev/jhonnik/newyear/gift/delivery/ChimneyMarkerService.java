package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.ChimneyMarkerObject;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.waypointarrow.data.WaypointArrow;
import gg.cristalix.wada.math.Relative;
import gg.cristalix.wada.math.V3;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ChimneyMarkerService {

    private final GiftDeliveryService deliveryService;
    private final VisualObjectService visualObjectService;

    private final Map<String, ChimneyMarkerObject> markersByKey = new HashMap<>();
    private final Map<UUID, ChimneyMarkerObject> visibleByPlayer = new HashMap<>();
    private final Map<UUID, WaypointArrow> arrowsByPlayer = new HashMap<>();
    private final Set<UUID> arrowHiddenByPlayer = new HashSet<>();

    public ChimneyMarkerService(
            GiftDeliveryService deliveryService,
            VisualObjectService visualObjectService,
            ConfigSupplier<GiftDeliveryConfig> config
    ) {
        this.deliveryService = deliveryService;
        this.visualObjectService = visualObjectService;

        registerMarkers();
        config.onReload(ignored -> reloadMarkers());
    }

    public ChimneyMarkerObject getMarker(UUID markerId) {
        if (markerId == null) {
            return null;
        }

        for (ChimneyMarkerObject marker : markersByKey.values()) {
            if (marker.getId().equals(markerId)) {
                return marker;
            }
        }

        return null;
    }

    public void setArrowHidden(Player bukkitPlayer, boolean hidden) {
        UUID playerId = bukkitPlayer.getUniqueId();

        if (hidden) {
            arrowHiddenByPlayer.add(playerId);
            removeArrow(playerId, bukkitPlayer);
        } else {
            arrowHiddenByPlayer.remove(playerId);
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player != null) {
            syncPlayer(player);
        }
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

            ChimneyMarkerObject marker = entry.getValue();
            marker.getWhoCanView().remove(playerId);
            marker.getViewers().remove(playerId);
            arrowsByPlayer.remove(playerId);
            arrowHiddenByPlayer.remove(playerId);
            return true;
        });

        arrowHiddenByPlayer.removeIf(playerId -> Bukkit.getPlayer(playerId) == null);
    }

    public void syncPlayer(NewYearPlayer player) {
        Chimney target = deliveryService.getTarget(player);
        ChimneyMarkerObject next = target == null ? null : markersByKey.get(key(target));

        UUID playerId = player.getId();
        Player bukkitPlayer = player.getPlayer();
        ChimneyMarkerObject previous = visibleByPlayer.get(playerId);

        if (previous != next) {
            removeArrow(playerId, bukkitPlayer);

            if (previous != null) {
                visualObjectService.removeViewers(player, previous);
                previous.getWhoCanView().remove(playerId);
                visibleByPlayer.remove(playerId);
            }

            if (next != null) {
                next.getWhoCanView().add(playerId);
                visibleByPlayer.put(playerId, next);
            }
        }

        if (next != null && !next.isViewing(playerId)) {
            visualObjectService.addViewers(player, next);
        }

        if (next == null || arrowHiddenByPlayer.contains(playerId)) {
            removeArrow(playerId, bukkitPlayer);
        } else if (!arrowsByPlayer.containsKey(playerId)) {
            WaypointArrow arrow = WaypointArrow.builder()
                    .location(next.getLocation())
                    .purpose("§eДоставить подарок")
                    .relative(Relative.TOP)
                    .position(new V3(0, 56))
                    .build();

            Wada.get().getWaypointArrowManager().show(arrow, bukkitPlayer);
            arrowsByPlayer.put(playerId, arrow);
        }
    }

    private void removeArrow(UUID playerId, Player player) {
        WaypointArrow arrow = arrowsByPlayer.remove(playerId);
        if (arrow != null && player != null) {
            Wada.get().getWaypointArrowManager().remove(arrow, player);
        }
    }

    private void reloadMarkers() {
        for (UUID playerId : new ArrayList<>(arrowsByPlayer.keySet())) {
            removeArrow(playerId, Bukkit.getPlayer(playerId));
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
}
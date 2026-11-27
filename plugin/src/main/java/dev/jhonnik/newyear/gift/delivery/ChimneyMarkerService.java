package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public final class ChimneyMarkerService {

    public static final String MARKER_KEY = "newyear:gift-delivery:normal";

    private final Function<NewYearPlayer, Chimney> targetProvider;
    private final Map<UUID, MarkerState> markersByPlayer = new HashMap<>();

    public ChimneyMarkerService(ConfigSupplier<GiftDeliveryConfig> config, Function<NewYearPlayer, Chimney> targetProvider) {
        this.targetProvider = targetProvider;
        config.onReload(ignored -> reloadMarkers());
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                syncPlayer(player);
            }
        }

        markersByPlayer.keySet().removeIf(
                playerId -> Bukkit.getPlayer(playerId) == null
        );
    }

    public void syncPlayer(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        UUID playerId = player.getId();
        Chimney chimney = targetProvider.apply(player);
        if (chimney == null) {
            removeWorldMarker(playerId, bukkitPlayer);
            return;
        }

        String targetKey = key(chimney);
        MarkerState previous = markersByPlayer.get(playerId);

        if (previous != null && previous.targetKey().equals(targetKey)) {
            return;
        }

        if (previous != null) {
            Wada.get().getWorldMarkerManager()
                    .remove(previous.marker(), bukkitPlayer);
        }

        WorldMarker marker = WorldMarker.builder()
                .key(MARKER_KEY)
                .location(chimney.location().clone().add(
                        0,
                        chimney.markerOffsetY(),
                        0
                ))
                .ownerName(NewYearI18n.GIFT_CHIMNEY_MARKER_SERVICE_GIFT_DELIVERY)
                .color(Palette.GREEN)
                .build();

        Wada.get().getWorldMarkerManager().show(marker, bukkitPlayer);
        markersByPlayer.put(playerId, new MarkerState(targetKey, marker));
    }

    private void removeWorldMarker(UUID playerId, Player player) {
        MarkerState removed = markersByPlayer.remove(playerId);
        if (removed != null && player != null) {
            Wada.get().getWorldMarkerManager().remove(removed.marker(), player);
        }
    }

    private void reloadMarkers() {
        for (UUID playerId : new ArrayList<>(markersByPlayer.keySet())) {
            removeWorldMarker(playerId, Bukkit.getPlayer(playerId));
        }
    }

    private static String key(Chimney chimney) {
        return chimney.worldId() + "\u0000" + chimney.id();
    }

    private record MarkerState(String targetKey, WorldMarker marker) {
    }
}

package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.flower.config.FlowerBloomConfig;
import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestSpeedProvider;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class FlowerBloomService {

    private final MessageService messages;
    private final FlowerHarvestSpeedProvider speeds;
    private final ConfigSupplier<FlowerConfig> config;
    private final Map<UUID, State> states = new HashMap<>();

    public FlowerBloomService(MessageService messages, FlowerHarvestSpeedProvider speeds,
                            ConfigSupplier<FlowerConfig> config) {
        this.messages = messages;
        this.speeds = speeds;
        this.config = config;
    }

    public HarvestBonus getBonus(NewYearPlayer player, SpawnedFlower flower) {
        State state = states.get(player.getId());
        Player bukkitPlayer = player.getPlayer();
        boolean active = config.get().getBloom().isEnabled()
                && state != null && state.flower == flower
                && System.currentTimeMillis() < state.expiresAt
                && bukkitPlayer != null && matchesContext(player, bukkitPlayer, state)
                && isNearby(player, bukkitPlayer.getLocation(), flower);
        return active ? new HarvestBonus(2, 2.0) : new HarvestBonus(1, 1.0);
    }

    public void onHarvested(NewYearPlayer player, SpawnedFlower flower) {
        State state = states.get(player.getId());
        if (state != null && state.flower == flower) {
            clear(player, state, System.currentTimeMillis());
        }
    }

    public void tick() {
        long now = System.currentTimeMillis();
        FlowerBloomConfig settings = config.get().getBloom();
        Set<UUID> online = new HashSet<>();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null) {
                continue;
            }
            online.add(player.getId());
            State state = states.get(player.getId());
            if (!settings.isEnabled() || !player.isModsLoaded()
                    || player.getCurrentWorld() == null || bukkitPlayer.isDead()) {
                if (state != null) {
                    if (state.flower != null) {
                        sendHidden(player);
                    }
                    states.remove(player.getId());
                }
                continue;
            }
            if (state == null || !matchesContext(player, bukkitPlayer, state)) {
                if (state != null && state.flower != null) {
                    sendHidden(player);
                }
                state = new State(bukkitPlayer.getWorld().getUID(),
                        player.getCurrentWorld().getId(), player.getRebirth(),
                        now + settings.getInterval().toMillis());
                states.put(player.getId(), state);
            }
            Location location = bukkitPlayer.getLocation();
            if (state.flower != null) {
                if (now >= state.expiresAt || !isNearby(player, location, state.flower)) {
                    clear(player, state, now);
                }
                continue;
            }
            if (now < state.nextAt) {
                continue;
            }

            SpawnedFlower nearest = null;
            double nearestDistance = Double.POSITIVE_INFINITY;
            for (SpawnedFlower flower : player.getFlowers().values()) {
                if (!isNearby(player, location, flower)) {
                    continue;
                }
                double speed = speeds.getSpeedMultiplier(player, flower);
                if (!Double.isFinite(speed) || speed <= 0) {
                    continue;
                }
                FlowerPoint point = flower.getPoint();
                double dx = location.getX() - point.x() - 0.5;
                double dy = location.getY() - point.y();
                double dz = location.getZ() - point.z() - 0.5;
                double distance = dx * dx + dy * dy + dz * dz;
                if (distance < nearestDistance) {
                    nearest = flower;
                    nearestDistance = distance;
                }
            }
            if (nearest == null) {

                state.nextAt = now + 1_000;
                continue;
            }
            state.flower = nearest;
            state.expiresAt = now + settings.getDuration().toMillis();
            messages.send(bukkitPlayer, FlowerBloomPayload.CHANNEL,
                    new FlowerBloomPayload(true, state.flower.getVisualObject().getId()));
        }
        states.keySet().retainAll(online);
    }

    private boolean matchesContext(NewYearPlayer player, Player bukkitPlayer, State state) {
        return player.getCurrentWorld() != null
                && state.rebirth == player.getRebirth()
                && state.worldId.equals(bukkitPlayer.getWorld().getUID())
                && state.locationId.equals(player.getCurrentWorld().getId());
    }

    private boolean isNearby(NewYearPlayer player, Location location, SpawnedFlower flower) {
        FlowerPoint point = flower.getPoint();
        if (!flower.isSpawned() || player.getFlowers().get(point.position()) != flower
                || !point.worldId().equals(location.getWorld().getUID())
                || player.getCurrentWorld() == null
                || !point.worldName().equals(player.getCurrentWorld().getId())) {
            return false;
        }
        double radius = config.get().getBloom().getSearchRadius();
        double dx = location.getX() - point.x() - 0.5;
        double dy = location.getY() - point.y();
        double dz = location.getZ() - point.z() - 0.5;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    private void clear(NewYearPlayer player, State state, long now) {
        state.flower = null;
        state.nextAt = now + config.get().getBloom().getInterval().toMillis();
        sendHidden(player);
    }

    private void sendHidden(NewYearPlayer player) {
        messages.send(player.getPlayer(), FlowerBloomPayload.CHANNEL, FlowerBloomPayload.hidden());
    }

    public record HarvestBonus(int quantityMultiplier, double snowflakeMultiplier) {
    }

    private static final class State {
        private final UUID worldId;
        private final String locationId;
        private final int rebirth;
        private long nextAt;
        private long expiresAt;
        private SpawnedFlower flower;

        private State(UUID worldId, String locationId, int rebirth, long nextAt) {
            this.worldId = worldId;
            this.locationId = locationId;
            this.rebirth = rebirth;
            this.nextAt = nextAt;
        }
    }
}

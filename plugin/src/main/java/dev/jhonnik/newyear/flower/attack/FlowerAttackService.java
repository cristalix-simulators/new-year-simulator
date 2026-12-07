package dev.jhonnik.newyear.flower.attack;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

public class FlowerAttackService {

    private final Map<UUID, SpawnedFlower> sessions = new HashMap<>();
    private final List<UUID> tickPlayers = new ArrayList<>();
    private final Map<UUID, Long> lastHitNanos = new HashMap<>();
    private final Map<UUID, Long> sentCooldownMillis = new HashMap<>();
    private final FlowerToolStatsService tools;
    private final MessageService messages;
    private final BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler;

    public FlowerAttackService(
            FlowerToolStatsService tools,
            MessageService messages,
            BiConsumer<NewYearPlayer, SpawnedFlower> completionHandler
    ) {
        this.tools = tools;
        this.messages = messages;
        this.completionHandler = completionHandler;
    }

    public void startAttack(NewYearPlayer player, SpawnedFlower flower) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !canContinue(player, bukkitPlayer, flower)) {
            stopAttack(player);
            return;
        }
        if (sessions.get(player.getId()) == flower) {
            return;
        }
        stopAttack(player);
        sessions.put(player.getId(), flower);
        sendState(player, flower, true);
    }

    public void stopAttack(NewYearPlayer player) {
        SpawnedFlower flower = sessions.remove(player.getId());
        if (flower != null) {
            sendState(player, flower, false);
        }
    }

    public void stopAttack(UUID playerId) {
        SpawnedFlower flower = sessions.remove(playerId);
        if (flower == null) {
            return;
        }
        Player bukkitPlayer = Bukkit.getPlayer(playerId);
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player != null) {
            sendState(player, flower, false);
        }
    }

    public boolean isAttacking(NewYearPlayer player) {
        return sessions.containsKey(player.getId());
    }

    public boolean isAttacking(NewYearPlayer player, SpawnedFlower flower) {
        return sessions.get(player.getId()) == flower;
    }

    public void tick() {
        if (sessions.isEmpty()) {
            return;
        }
        long now = System.nanoTime();
        // A completed flower can stop the sessions of other players, so the walk goes over a snapshot of the ids.
        // The buffer is reused to keep the tick free of allocations.
        tickPlayers.addAll(sessions.keySet());
        try {
            for (UUID playerId : tickPlayers) {
                SpawnedFlower flower = sessions.get(playerId);
                if (flower != null) {
                    tickSession(playerId, flower, now);
                }
            }
        } finally {
            tickPlayers.clear();
        }
    }

    private void tickSession(UUID playerId, SpawnedFlower flower, long now) {
        Player bukkitPlayer = Bukkit.getPlayer(playerId);
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            destroy(playerId);
            return;
        }
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            destroy(playerId);
            return;
        }
        if (!canContinue(player, bukkitPlayer, flower)) {
            stopAttack(player);
            return;
        }

        long cooldownMillis = tools.getCooldownMillis(player);
        Long sentCooldown = sentCooldownMillis.get(playerId);
        if (sentCooldown == null || sentCooldown.longValue() != cooldownMillis) {
            sendState(player, flower, true);
        }
        long cooldown = TimeUnit.MILLISECONDS.toNanos(cooldownMillis);
        Long previous = lastHitNanos.get(playerId);
        if (previous != null && now - previous < cooldown) {
            return;
        }
        lastHitNanos.put(playerId, now);

        if (!flower.isDestroyed()) {
            flower.damage(tools.getDamage(player));
            sendState(player, flower, true);
        }
        if (!flower.isDestroyed()) {
            return;
        }

        completionHandler.accept(player, flower);
        if (!flower.isSpawned()) {
            sessions.remove(playerId, flower);
        }
    }

    private boolean canContinue(NewYearPlayer player, Player bukkitPlayer, SpawnedFlower flower) {
        if (!bukkitPlayer.isOnline() || bukkitPlayer.isDead() || !player.isModsLoaded()
                || !flower.isSpawned() || !tools.canHit(player)) {
            return false;
        }
        if (player.getFlowers().get(flower.getPoint().position()) != flower) {
            return false;
        }
        if (player.getCurrentWorld() == null
                || !flower.getPoint().worldName().equals(player.getCurrentWorld().getId())) {
            return false;
        }
        Location target = flower.getVisualObject().getLocation();
        if (target.getWorld() == null
                || !target.getWorld().getUID().equals(bukkitPlayer.getWorld().getUID())) {
            return false;
        }
        return bukkitPlayer.getLocation().distanceSquared(target)
                <= FlowerAttackConstants.MAX_DISTANCE_SQUARED;
    }

    private void sendState(NewYearPlayer player, SpawnedFlower flower, boolean attacking) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }
        long totalCooldown = tools.getCooldownMillis(player);
        Long lastHit = lastHitNanos.get(player.getId());
        long remainingNanos = lastHit == null ? 0 : Math.max(0L,
                TimeUnit.MILLISECONDS.toNanos(totalCooldown) - Math.max(0L, System.nanoTime() - lastHit));
        long remainingMillis = (long) Math.ceil(remainingNanos / 1_000_000.0);
        sentCooldownMillis.put(player.getId(), totalCooldown);
        messages.send(bukkitPlayer, FlowerAttackStatePayload.CHANNEL,
                new FlowerAttackStatePayload(flower.getVisualObject().getId(), attacking,
                        flower.getHealth(), flower.getMaxHealth(), totalCooldown, remainingMillis));
    }

    public void destroy(UUID playerId) {
        sessions.remove(playerId);
        lastHitNanos.remove(playerId);
        sentCooldownMillis.remove(playerId);
    }
}

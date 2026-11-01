package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.sound.NewYearSoundService;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.WorldUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

public class TreeAttackService {

    private final NewYearSoundService sounds;
    private final TreeWeakSpotService weakSpots;

    private final TreeTargetService targetService;
    private final TreeHitService hitService;
    private final TreeToolStatsService toolStatsService;
    private final MessageService messageService;

    private final Set<UUID> attacking = new HashSet<>();
    private final Map<UUID, Long> nextHitAt = new HashMap<>();
    private final Map<UUID, Long> lastCooldownMillis = new HashMap<>();
    private final Map<UUID, FocusState> sentFocus = new HashMap<>();

    public TreeAttackService(
            TreeTargetService targetService,
            TreeHitService hitService,
            TreeToolStatsService toolStatsService,
            MessageService messageService,
            NewYearSoundService sounds,
            TreeWeakSpotService weakSpots
    ) {
        this.targetService = targetService;
        this.hitService = hitService;
        this.toolStatsService = toolStatsService;
        this.messageService = messageService;
        this.sounds = sounds;
        this.weakSpots = weakSpots;
    }

    public void setAttacking(UUID playerId, boolean value) {
        if (value) {
            attacking.add(playerId);
        } else {
            attacking.remove(playerId);
        }
    }

    public void tick() {
        long now = System.currentTimeMillis();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null) {
                continue;
            }

            UUID playerId = bukkitPlayer.getUniqueId();
            TreeTarget target = targetService.findTarget(bukkitPlayer, player);
            weakSpots.focus(bukkitPlayer, toolStatsService.canHit(player) ? target : null);

            if (attacking.contains(playerId)
                    && target != null
                    && toolStatsService.canHit(player)
                    && now >= nextHitAt.getOrDefault(playerId, 0L)) {

                boolean precise = weakSpots.matches(bukkitPlayer, target);
                TreeHitResult result = hitService.hit(
                        player,
                        target.worldId(),
                        target.blockKey(),
                        precise ? weakSpots.getDamageMultiplier() : 1.0
                );

                if (result != null && result.wasApplied()) {
                    long cooldown = toolStatsService.getCooldownMillis(player);
                    nextHitAt.put(playerId, now + cooldown);
                    lastCooldownMillis.put(playerId, cooldown);

                    messageService.send(bukkitPlayer, TreeAttackPayload.HIT_FEEDBACK_CHANNEL, precise ? "precise" : "hit");

                    Location hitLocation = new Location(
                            bukkitPlayer.getWorld(),
                            WorldUtils.getBlockX(target.blockKey()) + 0.5,
                            WorldUtils.getBlockY(target.blockKey()) + 0.5,
                            WorldUtils.getBlockZ(target.blockKey()) + 0.5
                    );

                    sounds.playWorld(
                            hitLocation,
                            "wood_hit",
                            1.0F,
                            precise ? 1.5F : 1.0F
                    );

                    if (result.destroyed()) {
                        weakSpots.clear(bukkitPlayer);
                        target = null;
                    } else if (precise) {
                        weakSpots.move(bukkitPlayer, target);
                    }
                }
            }
            updateFocus(bukkitPlayer, target, now);
        }
    }

    private void updateFocus(Player player, TreeTarget target, long now) {
        UUID playerId = player.getUniqueId();

        if (target == null) {
            if (sentFocus.remove(playerId) != null) {
                messageService.send(player, TreeFocusPayload.CHANNEL, TreeFocusPayload.hidden());
            }
            return;
        }

        Tree tree = target.tree();
        long next = nextHitAt.getOrDefault(playerId, 0L);

        NewYearPlayer simulatorPlayer = player.getBungeePlayer();
        long total = simulatorPlayer != null && toolStatsService.canHit(simulatorPlayer)
                ? toolStatsService.getCooldownMillis(simulatorPlayer)
                : 0L;

        FocusState current = new FocusState(tree, tree.getDurability(), next, total);

        if (current.equals(sentFocus.get(playerId))) {
            return;
        }
        sentFocus.put(playerId, current);

        messageService.send(
                player,
                TreeFocusPayload.CHANNEL,
                new TreeFocusPayload(
                        true,
                        tree.getPlacement().definition().getDisplayName(),
                        tree.getDurability(),
                        tree.getMaxDurability(),
                        Math.max(0L, next - now),
                        total
                )
        );
    }

    public void destroy(UUID playerId) {
        weakSpots.destroy(playerId);
        attacking.remove(playerId);
        nextHitAt.remove(playerId);
        lastCooldownMillis.remove(playerId);
        sentFocus.remove(playerId);
    }

    private record FocusState(
            Tree tree,
            int durability,
            long nextHitAt,
            long cooldownMillis
    ) {
    }
}

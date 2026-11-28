package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import dev.jhonnik.newyear.tree.tool.TreeToolStatsService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.WorldUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

public class TreeAttackService {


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
            MessageService messageService
    ) {
        this.targetService = targetService;
        this.hitService = hitService;
        this.toolStatsService = toolStatsService;
        this.messageService = messageService;
    }

    public void setAttacking(UUID playerId, boolean value) {
        if (value) {
            attacking.add(playerId);
        } else {
            attacking.remove(playerId);
        }
    }

    public boolean isAttacking(UUID playerId) {
        return attacking.contains(playerId);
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

            if (isAttacking(playerId)
                    && target != null
                    && toolStatsService.canHit(player)
                    && now >= nextHitAt.getOrDefault(playerId, 0L)) {

                TreeHitResult result = hitService.hit(
                        player,
                        target.worldId(),
                        target.blockKey()
                );

                if (result != null && result.wasApplied()) {
                    long cooldown = toolStatsService.getCooldownMillis(player);
                    nextHitAt.put(playerId, now + cooldown);
                    lastCooldownMillis.put(playerId, cooldown);

                    messageService.send(bukkitPlayer, TreeAttackPayload.HIT_FEEDBACK_CHANNEL, "hit");

                    Location hitLocation = new Location(
                            bukkitPlayer.getWorld(),
                            WorldUtils.getBlockX(target.blockKey()) + 0.5,
                            WorldUtils.getBlockY(target.blockKey()) + 0.5,
                            WorldUtils.getBlockZ(target.blockKey()) + 0.5
                    );

                    Wada.get().getSoundPlayer().playWorld(Sound.builder()
                            .url(NewYearSound.WOOD_HIT)
                            .location(hitLocation)
                            .volume(1.0f)
                            .pitch(1.0f)
                            .category(SoundCategory.MASTER)
                            .build());

                    if (result.destroyed()) {
                        target = null;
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
                        tree.getPlacement().definition().getLevel(),
                        tree.getDurability(),
                        tree.getMaxDurability(),
                        Math.max(0L, next - now),
                        total
                )
        );
    }

    public void destroy(UUID playerId) {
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

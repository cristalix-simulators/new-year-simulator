package dev.jhonnik.newyear.tree.listener;

import dev.jhonnik.newyear.tree.TreeAttackPayload;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.matswuuu.message.PayloadListener;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public class TreeAttackPayloadListener implements PayloadListener<TreeAttackPayload> {

    private final TreeAttackService attackService;

    public TreeAttackPayloadListener(TreeAttackService attackService) {
        this.attackService = attackService;
    }

    @Override
    public @NonNull String getChannel() {
        return TreeAttackPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull TreeAttackPayload payload) {
        if (player.getBungeePlayer() == null) return;

        attackService.setAttacking(player.getUniqueId(), payload.isAttacking());
    }
}

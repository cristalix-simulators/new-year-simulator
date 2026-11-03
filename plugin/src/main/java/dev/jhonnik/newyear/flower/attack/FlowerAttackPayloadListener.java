package dev.jhonnik.newyear.flower.attack;

import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.UUID;

public class FlowerAttackPayloadListener implements PayloadListener<FlowerAttackPayload> {

    private final FlowerService flowerService;
    private final FlowerAttackService attackService;

    public FlowerAttackPayloadListener(
            FlowerService flowerService,
            FlowerAttackService attackService
    ) {
        this.flowerService = flowerService;
        this.attackService = attackService;
    }

    @Override
    public @NotNull String getChannel() {
        return FlowerAttackPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull FlowerAttackPayload payload) {
        NewYearPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) {
            return;
        }

        if (!payload.isAttacking()) {
            attackService.stopAttack(simulatorPlayer);
            return;
        }

        UUID flowerId = payload.getFlowerId();

        if (flowerId == null) {
            attackService.stopAttack(simulatorPlayer);
            return;
        }

        Optional<SpawnedFlower> flowerOptional = flowerService.getFlower(
                simulatorPlayer,
                flowerId
        );

        if (flowerOptional.isEmpty()) {
            attackService.stopAttack(simulatorPlayer);
            return;
        }

        SpawnedFlower flower = flowerOptional.get();

        attackService.startAttack(simulatorPlayer, flower);
    }
}

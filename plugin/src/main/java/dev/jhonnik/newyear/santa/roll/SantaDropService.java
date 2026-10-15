package dev.jhonnik.newyear.santa.roll;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.santa.SantaDrop;
import dev.jhonnik.newyear.santa.SantaService;
import dev.jhonnik.newyear.santa.config.SantaRewardEntryDefinition;
import dev.jhonnik.newyear.santa.visual.SantaVisualService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
public final class SantaDropService {

    private final SantaService santaService;
    private final SantaVisualService visualService;
    private final RewardService rewardService;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    private final Map<UUID, Receipt> receipts = new HashMap<>();

    public SantaDropService(
            SantaService santaService,
            SantaVisualService visualService,
            RewardService rewardService,
            GameObjectService gameObjectService,
            MessageService messageService
    ) {
        this.santaService = santaService;
        this.visualService = visualService;
        this.rewardService = rewardService;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
    }

    public void pickup(NewYearPlayer player, PickupSantaDropRequest request) {
        requireMainThread();

        if (request.getRequestId() == null || request.getDropId() == null) {
            return;
        }

        receipts.values().removeIf(receipt -> receipt.expiresAt < System.currentTimeMillis());

        Receipt existing = receipts.get(request.getDropId());

        if (existing != null) {
            if (existing.ownerId.equals(player.getId())) {
                send(player, request.getRequestId(), existing.payload);
            } else {
                sendError(player, request, "Этот подарок предназначен другому игроку");
            }
            return;
        }

        Receipt receipt = null;

        try {
            SantaDrop drop = santaService.requirePickupDrop(player, request.getDropId());

            List<SantaRewardEntryDefinition> definitions = drop.getRewardPool().getEntries();

            List<SantaRollEntry> entries = new ArrayList<>();

            for (SantaRewardEntryDefinition definition : definitions) {
                entries.add(describe(player, definition));
            }

            SantaRewardEntryDefinition winner =
                    new WeightedRandomPicker<>(definitions, SantaRewardEntryDefinition::getWeight).pick();

            for (Reward reward : winner.getRewards()) {
                rewardService.findHandler(player, reward);
            }

            var roll = drop.getRollConfig();

            SantaRollPayload payload = new SantaRollPayload(
                    null,
                    drop.getId(),
                    roll.getTitle(),
                    roll.getDuration().toMillis(),
                    roll.getResultDuration().toMillis(),
                    entries,
                    winner.getId(),
                    "Выдача подарка не завершена"
            );

            receipt = new Receipt(
                    player.getId(),
                    drop.getExpiresAt() + 60_000L,
                    payload
            );

            receipts.put(drop.getId(), receipt);
            santaService.consumeDrop(drop);

            rewardService.reward(winner.getRewards(), player);

            payload.setError(null);

            log.info(
                    "Santa gift claimed. playerId={}, dropId={}, rewardEntryId={}",
                    player.getId(),
                    drop.getId(),
                    winner.getId()
            );
        } catch (MenuException exception) {
            if (receipt == null) {
                sendError(player, request, exception.getMessage());
                return;
            }

            log.error(
                    "Failed to grant claimed Santa gift. playerId={}, dropId={}",
                    player.getId(),
                    request.getDropId(),
                    exception
            );

            receipt.payload.setError("Ошибка выдачи подарка.");
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to claim Santa gift. playerId={}, dropId={}, claimStarted={}",
                    player.getId(),
                    request.getDropId(),
                    receipt != null,
                    exception
            );

            if (receipt == null) {
                sendError(player, request, "Не удалось открыть подарок");
                return;
            }

            receipt.payload.setError("Ошибка выдачи подарка.");
        }

        try {
            visualService.tick();
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to synchronize claimed Santa gift. dropId={}",
                    request.getDropId(),
                    exception
            );
        }

        send(player, request.getRequestId(), receipt.payload);
    }

    private SantaRollEntry describe(NewYearPlayer player, SantaRewardEntryDefinition entry) {
        List<SantaRollEntry.Part> parts = new ArrayList<>();

        for (Reward reward : entry.getRewards()) {
            Display display = reward.getDisplay();
            String name;
            BigNumber quantity;

            if (reward instanceof GameObjectReward objectReward) {
                GameObjectDefinition<?> definition = gameObjectService.requireDefinition(objectReward.getName());

                name = definition.getDisplayName();
                quantity = objectReward.getQuantity();

                if (display == null) {
                    display = definition.getDisplay();
                }
            } else {
                name = rewardService.getDescription(player, null, reward).getDisplayName();

                quantity = rewardService.getQuantity(player, reward);
            }

            parts.add(new SantaRollEntry.Part(
                    name == null ? "Награда" : name,
                    quantity == null ? "" : BigNumber.format(quantity),
                    display
            ));
        }

        return new SantaRollEntry(entry.getId(), entry.getWeight(), parts);
    }

    private void sendError(NewYearPlayer player, PickupSantaDropRequest request, String error) {
        send(
                player,
                request.getRequestId(),
                new SantaRollPayload(
                        null,
                        request.getDropId(),
                        null,
                        0,
                        0,
                        List.of(),
                        null,
                        error
                )
        );
    }

    private void send(NewYearPlayer player, UUID requestId, SantaRollPayload source) {
        SantaRollPayload response = new SantaRollPayload(
                requestId,
                source.getDropId(),
                source.getTitle(),
                source.getDurationMillis(),
                source.getResultDurationMillis(),
                source.getEntries(),
                source.getWinnerId(),
                source.getError()
        );

        messageService.send(
                player.getPlayer(),
                SantaRollPayload.CHANNEL,
                response
        );
    }

    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Santa pickup must run on the Bukkit main thread");
        }
    }

    private record Receipt(
            UUID ownerId,
            long expiresAt,
            SantaRollPayload payload
    ) {
    }
}
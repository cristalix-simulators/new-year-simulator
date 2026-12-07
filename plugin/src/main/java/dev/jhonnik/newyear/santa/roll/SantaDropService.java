package dev.jhonnik.newyear.santa.roll;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.santa.SantaDrop;
import dev.jhonnik.newyear.santa.SantaService;
import dev.jhonnik.newyear.santa.donate.EventGiftCollectorDonateProcessor;
import org.bukkit.Bukkit;
import dev.jhonnik.newyear.santa.config.SantaRewardEntryDefinition;
import dev.jhonnik.newyear.santa.visual.SantaVisualService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.random.BigNumberRange;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public final class SantaDropService {

    private final SantaService santaService;
    private final SantaVisualService visualService;
    private final RewardService rewardService;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;
    private final NewYearPlayerService playerService;

    private final Map<UUID, Receipt> receipts = new HashMap<>();
    private long nextReceiptCleanupAt;

    public SantaDropService(
            SantaService santaService,
            SantaVisualService visualService,
            RewardService rewardService,
            GameObjectService gameObjectService,
            MessageService messageService,
            NewYearPlayerService playerService
    ) {
        this.santaService = santaService;
        this.visualService = visualService;
        this.rewardService = rewardService;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
        this.playerService = playerService;
    }

    public void destroy(UUID playerId) {
        receipts.values().removeIf(receipt -> receipt.ownerId.equals(playerId));
    }

    public void pickup(NewYearPlayer player, PickupSantaDropRequest request) {
        pickup(player, request, false);
    }

    public void collectAutomatically() {
        long now = System.currentTimeMillis();
        List<Map.Entry<NewYearPlayer, SantaDrop>> collected = null;
        for (SantaDrop drop : santaService.getDrops()) {
            if (!drop.isLanded(now) || drop.isExpired(now)) continue;
            var bukkitPlayer = Bukkit.getPlayer(drop.getOwnerId());
            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) continue;
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null || !player.isModsLoaded()
                    || !player.hasPerk(EventGiftCollectorDonateProcessor.ID)
                    || !bukkitPlayer.getWorld().equals(drop.getLandingLocation().getWorld())) continue;
            if (collected == null) {
                collected = new ArrayList<>();
            }
            collected.add(Map.entry(player, drop));
        }
        if (collected == null) {
            return;
        }
        // A pickup removes the drop, so it runs after the walk over the live view.
        for (Map.Entry<NewYearPlayer, SantaDrop> entry : collected) {
            PickupSantaDropRequest request = new PickupSantaDropRequest();
            request.setRequestId(UUID.randomUUID());
            request.setDropId(entry.getValue().getId());
            pickup(entry.getKey(), request, true);
        }
    }

    private void pickup(NewYearPlayer player, PickupSantaDropRequest request, boolean automatic) {
        if (request.getRequestId() == null || request.getDropId() == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now >= nextReceiptCleanupAt) {
            receipts.values().removeIf(receipt -> receipt.completed && receipt.expiresAt < now);
            nextReceiptCleanupAt = now + 10_000L;
        }

        Receipt receipt = receipts.get(request.getDropId());
        if (receipt != null && !receipt.ownerId.equals(player.getId())) {
            sendError(player, request, NewYearI18n.SANTA_SANTA_SERVICE_GIFT_FOR_OTHER);
            return;
        }

        try {
            if (receipt == null) {
                receipt = createReceipt(player, request.getDropId(), automatic);
                receipts.put(request.getDropId(), receipt);
            }

            if (!receipt.completed) {
                while (receipt.nextReward < receipt.rewards.size()) {
                    Reward reward = receipt.rewards.get(receipt.nextReward);
                    grantReward(player, reward);
                    receipt.nextReward++;
                }
                SantaDrop drop = santaService.getDrop(request.getDropId());
                if (drop != null) {
                    santaService.consumeDrop(drop);
                }
                receipt.completed = true;
                receipt.expiresAt = System.currentTimeMillis() + 120_000L;
                receipt.payload.setError(null);
                log.info(
                        "Santa gift claimed. playerId={}, dropId={}, rewardEntryId={}",
                        player.getId(),
                        request.getDropId(),
                        receipt.payload.getWinnerId()
                );
            }
        } catch (MenuException exception) {
            if (receipt == null) {
                if (!automatic) sendError(player, request, exception.getMessage());
                return;
            }

            receipt.payload.setError(exception.getMessage());
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to claim Santa gift. playerId={}, dropId={}, claimStarted={}",
                    player.getId(),
                    request.getDropId(),
                    receipt != null,
                    exception
            );

            if (receipt == null) {
                if (!automatic) sendError(player, request, NewYearI18n.SANTA_SANTA_DROP_SERVICE_OPEN_FAILED);
                return;
            }

            receipt.payload.setError(NewYearI18n.SANTA_SANTA_DROP_SERVICE_GIVE_ERROR);
        }

        try {
            if (receipt.completed) {
                visualService.removeDrop(request.getDropId());
            }
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to synchronize claimed Santa gift. dropId={}",
                    request.getDropId(),
                    exception
            );
        }

        if (!automatic || receipt.completed) {
            send(player, automatic ? null : request.getRequestId(), receipt.payload);
        }
    }

    private Receipt createReceipt(NewYearPlayer player, UUID dropId, boolean automatic) {
        SantaDrop drop = santaService.requirePickupDrop(player, dropId, automatic);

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
                NewYearI18n.SANTA_SANTA_DROP_SERVICE_GIVE_INCOMPLETE
        );

        Receipt receipt = new Receipt(
                player.getId(),
                drop.getExpiresAt() + 60_000L,
                payload,
                resolveRewards(player, winner.getRewards())
        );

        drop.startClaim();
        return receipt;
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
                quantity = rewardService.getQuantity(player, reward);

                if (display == null) {
                    display = definition.getDisplay();
                }
            } else {
                name = rewardService.getDescription(player, null, reward).getDisplayName();

                quantity = rewardService.getQuantity(player, reward);
            }

            parts.add(new SantaRollEntry.Part(
                    name == null ? "i18n.simulator.rebirth.talent.reward_label" : name,
                    quantity == null ? "" : BigNumber.format(quantity),
                    display
            ));
        }

        return new SantaRollEntry(entry.getId(), entry.getWeight(), parts);
    }

    private void grantReward(NewYearPlayer player, Reward reward) {
        if (reward instanceof GameObjectReward objectReward) {
            var object = gameObjectService.create(objectReward.getName(), player);
            if (object instanceof CountableItem countable) {
                BigNumber quantity = objectReward.getQuantity().getMax();
                if (!quantity.greaterThan(BigNumber.ZERO)) {
                    return;
                }
                countable.setQuantity(quantity);
            }
            if (player.getInventory().isLimitReached(player.getInventory().getSection(object), object)
                    || !playerService.addItem(player, object)) {
                throw new MenuException(NewYearI18n.SANTA_SANTA_DROP_SERVICE_FREE_INVENTORY_SPACE);
            }
        } else {
            rewardService.reward(List.of(reward), player);
        }
    }

    private List<Reward> resolveRewards(NewYearPlayer player, List<Reward> rewards) {
        List<Reward> resolved = new ArrayList<>();
        for (Reward reward : rewards) {
            if (!(reward instanceof GameObjectReward objectReward)) {
                resolved.add(reward);
                continue;
            }
            if (objectReward.getProbability() < 1
                    && ThreadLocalRandom.current().nextDouble() >= objectReward.getProbability()) {
                continue;
            }

            BigNumber quantity = objectReward.isPercent()
                    ? rewardService.getQuantity(player, objectReward) : objectReward.getQuantity().random();
            GameObjectReward fixed = new GameObjectReward();
            fixed.setId(objectReward.getId());
            fixed.setName(objectReward.getName());
            fixed.setDisplay(objectReward.getDisplay());
            fixed.setQuantity(new BigNumberRange(quantity, quantity));
            fixed.setProbability(1);
            resolved.add(fixed);
        }
        return List.copyOf(resolved);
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

    private static final class Receipt {
        private final UUID ownerId;
        private long expiresAt;
        private final SantaRollPayload payload;
        private final List<Reward> rewards;
        private int nextReward;
        private boolean completed;

        private Receipt(UUID ownerId, long expiresAt, SantaRollPayload payload, List<Reward> rewards) {
            this.ownerId = ownerId;
            this.expiresAt = expiresAt;
            this.payload = payload;
            this.rewards = rewards;
        }
    }
}

package dev.jhonnik.newyear.fortune;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.jhonnik.newyear.fortune.config.FortuneWheelConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
public final class FortuneWheelService implements PayloadListener<FortuneWheelPayload.Request> {

    private final ConfigSupplier<FortuneWheelConfig> configSupplier;
    private final RewardService rewardService;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    private final Map<UUID, Receipt> receipts = new HashMap<>();

    public FortuneWheelService(
            ConfigSupplier<FortuneWheelConfig> configSupplier,
            RewardService rewardService,
            GameObjectService gameObjectService,
            MessageService messageService
    ) {
        this.configSupplier = configSupplier;
        this.rewardService = rewardService;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
    }

    @Override
    public @NonNull String getChannel() {
        return FortuneWheelPayload.REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, FortuneWheelPayload.@NonNull Request request) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException(
                    "Fortune wheel requests must run on the Bukkit main thread"
            );
        }

        if (request.getRequestId() == null || request.getWheelId() == null || request.getAction() == null || !bukkitPlayer.isOnline()) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || !player.isModsLoaded()) {
            return;
        }

        long now = System.currentTimeMillis();

        receipts.values().removeIf(receipt -> receipt.expiresAt() < now);

        Receipt previous = receipts.get(request.getRequestId());

        if (previous != null) {
            if (previous.playerId().equals(player.getId()) && previous.payload().getWheelId().equals(request.getWheelId())) {
                send(bukkitPlayer, previous.payload());
            }

            return;
        }

        FortuneWheelPayload response = new FortuneWheelPayload();
        response.setRequestId(request.getRequestId());
        response.setWheelId(request.getWheelId());

        boolean claimStarted = false;

        try {
            FortuneWheelConfig config = configSupplier.get();

            if (!config.isEnabled()) {
                throw new MenuException(NewYearI18n.FORTUNE_FORTUNE_WHEEL_SERVICE_WHEELS_UNAVAILABLE);
            }

            FortuneWheelConfig.Wheel wheel =
                    config.getWheels().get(request.getWheelId());

            if (wheel == null) {
                throw new MenuException(NewYearI18n.FORTUNE_FORTUNE_WHEEL_SERVICE_WHEEL_NOT_FOUND);
            }

            response.setTitle(wheel.getTitle());
            response.setDurationMillis(wheel.getSpinDuration().toMillis());

            long nextAvailable = player.getFortuneWheelAvailableAt().getOrDefault(request.getWheelId(), 0L);

            response.setNextAvailableAt(nextAvailable);

            for (FortuneWheelConfig.Section section : wheel.getSections()) {
                response.getSections().add(
                        new FortuneWheelPayload.Section(
                                section.getId(),
                                section.getTitle(),
                                resolveDisplay(section),
                                section.getWeight()
                        )
                );
            }

            if (request.getAction() == FortuneWheelPayload.Action.SPIN) {
                if (now < nextAvailable) {
                    throw new MenuException(NewYearI18n.FORTUNE_FORTUNE_WHEEL_SERVICE_SPIN_ON_COOLDOWN);
                }

                FortuneWheelConfig.Section winner =
                        new WeightedRandomPicker<>(wheel.getSections(), FortuneWheelConfig.Section::getWeight).pick();

                for (Reward reward : winner.getRewards()) {
                    rewardService.findHandler(player, reward);
                }

                long updatedAvailable = Math.addExact(now, wheel.getCooldown().toMillis());

                player.getFortuneWheelAvailableAt().put(request.getWheelId(), updatedAvailable);

                claimStarted = true;

                response.setNextAvailableAt(updatedAvailable);
                response.setWinnerId(winner.getId());

                rewardService.reward(winner.getRewards(), player);
                player.incrementStatistic("nye:fortune-wheel-spins", new BigNumber(1));

                log.info(
                        "Fortune wheel spun. playerId={}, wheelId={}, sectionId={}, nextAvailableAt={}",
                        player.getId(),
                        request.getWheelId(),
                        winner.getId(),
                        updatedAvailable
                );
            }
        } catch (MenuException exception) {
            if (claimStarted) {
                log.error(
                        "Failed to grant fortune wheel reward. playerId={}, wheelId={}",
                        player.getId(),
                        request.getWheelId(),
                        exception
                );

                response.setWinnerId(null);
                response.setError(NewYearI18n.FORTUNE_FORTUNE_WHEEL_SERVICE_REWARD_FAILED);
            } else {
                response.setError(exception.getMessage());
            }
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to process fortune wheel request. playerId={}, wheelId={}, claimStarted={}",
                    player.getId(),
                    request.getWheelId(),
                    claimStarted,
                    exception
            );

            response.setWinnerId(null);
            response.setError(NewYearI18n.FORTUNE_FORTUNE_WHEEL_SERVICE_SPIN_FAILED);
        }

        receipts.put(
                request.getRequestId(),
                new Receipt(player.getId(), now + 120_000L, response)
        );

        send(bukkitPlayer, response);
    }

    private Display resolveDisplay(FortuneWheelConfig.Section section) {
        if (section.getDisplay() != null) {
            return section.getDisplay();
        }

        for (Reward reward : section.getRewards()) {
            if (reward.getDisplay() != null) {
                return reward.getDisplay();
            }

            if (reward instanceof GameObjectReward objectReward) {
                Display display = gameObjectService.requireDefinition(objectReward.getName()).getDisplay();

                if (display != null) {
                    return display;
                }
            }
        }

        return null;
    }

    private void send(Player player, FortuneWheelPayload payload) {
        payload.setServerTime(System.currentTimeMillis());

        messageService.send(
                player,
                FortuneWheelPayload.CHANNEL,
                payload
        );
    }

    private record Receipt(
            UUID playerId,
            long expiresAt,
            FortuneWheelPayload payload
    ) {
    }
}
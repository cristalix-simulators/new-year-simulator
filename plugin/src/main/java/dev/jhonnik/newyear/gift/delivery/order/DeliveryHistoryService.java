package dev.jhonnik.newyear.gift.delivery.order;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.order.history.DeliveryHistoryRepository;
import dev.jhonnik.newyear.gift.delivery.order.menu.DeliveryOrderView;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class DeliveryHistoryService {

    private final DeliveryHistoryRepository repository;

    private final Map<UUID, CompletableFuture<Void>> pendingWrites = new HashMap<>();

    public DeliveryHistoryService(DeliveryHistoryRepository repository) {
        this.repository = repository;
    }

    public void recordNormal(
            NewYearPlayer player,
            Chimney chimney,
            Gift gift,
            BigNumber reward
    ) {
        DeliveryOrderView entry = new DeliveryOrderView();

        entry.setId(UUID.randomUUID());
        entry.setKind(DeliveryOrderView.Kind.NORMAL);
        entry.setStatus(DeliveryOrderView.Status.COMPLETED);

        entry.setWorldId(chimney.worldId());
        entry.setChimneyId(chimney.id());
        entry.setGiftDisplayName(gift.getDisplayName());
        entry.setToyName(gift.getToyName());
        entry.setGiftLevel(gift.getLevel());
        entry.setGiftRarity(gift.getToyRarity());
        entry.setWrapping(gift.getWrapping());

        entry.setFinishedAtMillis(System.currentTimeMillis());
        entry.setReward(reward.getFormatted());

        add(player, entry);
    }

    public void recordOrder(
            NewYearPlayer player,
            GiftOrder order,
            DeliveryOrderView.Status status,
            BigNumber reward,
            BigNumber extraReward
    ) {
        long now = System.currentTimeMillis();

        DeliveryOrderView entry = new DeliveryOrderView();

        entry.setId(order.getId());
        entry.setKind(DeliveryOrderView.Kind.URGENT);
        entry.setStatus(status);

        entry.setWorldId(order.getWorldId());
        entry.setChimneyId(order.getChimney().id());
        entry.setGiftDisplayName(order.getGiftDisplayName());
        entry.setGiftLevel(order.getGiftLevel());
        entry.setGiftRarity(order.getGiftRarity());
        entry.setWrapping(order.getWrapping());

        entry.setFinishedAtMillis(now);
        entry.setElapsedMillis(Math.max(
                0L,
                Math.min(now, order.getExpiresAtMillis()) - order.getStartedAtMillis()
        ));

        entry.setReward(reward == null ? null : reward.getFormatted());
        entry.setExtraReward(extraReward == null ? null : extraReward.getFormatted());

        add(player, entry);
    }

    private void add(NewYearPlayer player, DeliveryOrderView entry) {
        List<DeliveryOrderView> pending = player.getPendingDeliveryHistory();

        if (pending.stream().anyMatch(
                existing -> entry.getId().equals(existing.getId())
        )) {
            return;
        }

        pending.addFirst(entry);
        flush(player);
    }

    public CompletableFuture<Void> flush(NewYearPlayer player) {
        List<CompletableFuture<Void>> writes = new ArrayList<>();

        for (DeliveryOrderView entry : new ArrayList<>(player.getPendingDeliveryHistory())) {

            CompletableFuture<Void> write = pendingWrites.get(entry.getId());

            if (write == null) {
                write = repository.save(player.getId(), entry).orTimeout(10, TimeUnit.SECONDS);

                pendingWrites.put(entry.getId(), write);

                CompletableFuture<Void> currentWrite = write;

                write.whenCompleteAsync((ignored, error) -> {
                    pendingWrites.remove(entry.getId(), currentWrite);

                    if (error != null) {
                        log.error(
                                "Failed to save delivery history. playerId={}, entryId={}",
                                player.getId(),
                                entry.getId(),
                                error
                        );
                        return;
                    }

                    player.getPendingDeliveryHistory().removeIf(
                            existing -> entry.getId().equals(existing.getId())
                    );
                }, MinecraftServer.SERVER::postToMainThread);
            }

            writes.add(write);
        }

        return CompletableFuture.allOf(
                writes.toArray(new CompletableFuture<?>[0])
        );
    }

    public CompletableFuture<DeliveryHistoryRepository.Page> loadPage(NewYearPlayer player, String cursor) {
        return flush(player).thenCompose(
                ignored -> repository.loadPage(player.getId(), cursor).orTimeout(10, TimeUnit.SECONDS)
        );
    }
}

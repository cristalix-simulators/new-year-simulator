package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;

import java.util.*;

public class GiftStorageService {

    private final NewYearPlayerService playerService;
    private final GameObjectService gameObjectService;

    private final Map<UUID, Set<UUID>> reservedSlots = new HashMap<>();

    public GiftStorageService(NewYearPlayerService playerService, GameObjectService gameObjectService) {
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
    }

    public void initialize(NewYearPlayer player) {
        gameObjectService.normalize(player.getGiftStorage());
    }

    public int getCapacity(NewYearPlayer player) {
        return player.getEffectiveGiftStorageCapacity();
    }

    public boolean reserveSlot(NewYearPlayer player, UUID sessionId) {
        if (sessionId == null) return false;

        Set<UUID> playerReservations = reservedSlots.computeIfAbsent(
                player.getId(),
                ignored -> new HashSet<>()
        );

        if (playerReservations.contains(sessionId)) {
            return false;
        }

        if (player.getGiftStorage().size() + playerReservations.size() >= getCapacity(player)) {
            return false;
        }

        playerReservations.add(sessionId);
        return true;
    }

    public void releaseSlot(NewYearPlayer player, UUID sessionId) {
        if (sessionId == null) return;

        Set<UUID> playerReservations = reservedSlots.get(player.getId());
        if (playerReservations == null) return;

        playerReservations.remove(sessionId);

        if (playerReservations.isEmpty()) {
            reservedSlots.remove(player.getId());
        }
    }

    public boolean storeReserved(NewYearPlayer player, UUID sessionId, Gift gift) {
        if (sessionId == null || gift == null) return false;

        Set<UUID> playerReservations = reservedSlots.get(player.getId());

        if (playerReservations == null || !playerReservations.contains(sessionId)) {
            return false;
        }

        if (player.getGiftStorage().size() >= getCapacity(player)) {
            return false;
        }

        player.getGiftStorage().add(gift);

        playerReservations.remove(sessionId);

        if (playerReservations.isEmpty()) {
            reservedSlots.remove(player.getId());
        }

        return true;
    }

    public boolean store(NewYearPlayer player, Gift gift) {
        if (gift == null) {
            return false;
        }

        if (player.getGiftStorage().size() + getReservedSlots(player) >= getCapacity(player)) {
            return false;
        }

        player.getGiftStorage().add(gift);
        return true;
    }

    public List<Gift> withdraw(NewYearPlayer player, Set<UUID> requestedGiftIds) {
        if (requestedGiftIds == null || requestedGiftIds.isEmpty()) {
            return List.of();
        }

        int inventoryLimit = player.getInventory().getLimit(Gift.TYPE);
        int inventoryCount = player.getInventory().getItems(Gift.class).size();
        int freeSlots = Math.max(0, inventoryLimit - inventoryCount);

        if (freeSlots == 0) {
            return List.of();
        }

        List<Gift> moved = new ArrayList<>();
        Iterator<Gift> iterator = player.getGiftStorage().iterator();

        while (iterator.hasNext() && moved.size() < freeSlots) {
            Gift gift = iterator.next();

            if (!requestedGiftIds.contains(gift.getId())) {
                continue;
            }

            if (playerService.addItem(player, gift)) {
                iterator.remove();
                moved.add(gift);
            }
        }

        return moved;
    }

    public List<Gift> delete(NewYearPlayer player, Set<UUID> requestedGiftIds) {
        if (requestedGiftIds == null || requestedGiftIds.isEmpty()) {
            return List.of();
        }

        List<Gift> removed = new ArrayList<>();
        Iterator<Gift> iterator = player.getGiftStorage().iterator();

        while (iterator.hasNext()) {
            Gift gift = iterator.next();

            if (!requestedGiftIds.contains(gift.getId())) {
                continue;
            }

            iterator.remove();
            removed.add(gift);
        }

        return removed;
    }

    public int getReservedSlots(NewYearPlayer player) {
        return reservedSlots.getOrDefault(player.getId(), Collections.emptySet()).size();
    }

    public int getFreeSlots(NewYearPlayer player) {
        return Math.max(0, getCapacity(player) - player.getGiftStorage().size());
    }

    public void resetPlayer(NewYearPlayer player) {
        reservedSlots.remove(player.getId());
        player.getGiftStorage().clear();
    }
}

package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.guide.GuideGiftService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public class GiftSelectionService {

    @Setter
    private BooleanSupplier sleighEnabled = () -> false;

    private final MessageService messageService;
    private final DayNightService dayNightService;
    private final Predicate<NewYearPlayer> selectionBlocked;
    private final GuideGiftService guideGiftService;

    private final Map<UUID, UUID> selectedGifts = new HashMap<>();

    public GiftSelectionService(
            MessageService messageService,
            DayNightService dayNightService,
            Predicate<NewYearPlayer> selectionBlocked,
            GuideGiftService guideGiftService
    ) {
        this.messageService = messageService;
        this.dayNightService = dayNightService;
        this.selectionBlocked = selectionBlocked;
        this.guideGiftService = guideGiftService;
    }

    public void select(NewYearPlayer player, SelectDeliveryGiftPayload request) {
        UUID giftId = request.getGiftId();

        if (giftId == null) {
            selectedGifts.remove(player.getId());
            send(player, request.getRequestId(), true, "", null);
            return;
        }

        Gift gift = findGift(player, giftId);

        if (gift == null) {
            send(
                    player,
                    request.getRequestId(),
                    false,
                    NewYearI18n.GIFT_GIFT_SELECTION_SERVICE_GIFT_MISSING,
                    getSelectedGift(player)
            );
            return;
        }

        if (!sleighEnabled.getAsBoolean()) {
            guideGiftService.selectGift(player, giftId);
        }

        if (!isSelectionAllowed(player, giftId)) {
            clear(player);

            send(
                    player,
                    request.getRequestId(),
                    false,
                    sleighEnabled.getAsBoolean() ? NewYearI18n.GIFT_OPEN_SLEIGH_MENU : NewYearI18n.GIFT_GIFT_SELECTION_SERVICE_NIGHT_ONLY,
                    null
            );
            return;
        }

        if (selectionBlocked.test(player)) {
            clear(player);

            send(
                    player,
                    request.getRequestId(),
                    false,
                    NewYearI18n.GIFT_GIFT_SELECTION_SERVICE_NOT_IN_HARVEST_ZONE,
                    null
            );
            return;
        }

        selectedGifts.put(player.getId(), gift.getId());

        send(
                player,
                request.getRequestId(),
                true,
                "",
                gift
        );
    }

    private boolean isSelectionAllowed(NewYearPlayer player, UUID giftId) {
        if (player.getCraftDelivery().isReserved(giftId)) return false;
        if (sleighEnabled.getAsBoolean()) return false;
        return dayNightService.isNight() || guideGiftService.canDeliverAnytime(player, giftId);
    }

    public Gift getSelectedGift(NewYearPlayer player) {
        if (selectionBlocked.test(player)) {
            clear(player);
            return null;
        }

        UUID giftId = selectedGifts.get(player.getId());

        if (giftId == null) return null;

        if (!isSelectionAllowed(player, giftId)) {
            clear(player);
            return null;
        }

        Gift gift = findGift(player, giftId);

        if (gift == null) {
            clear(player);
        }

        return gift;
    }

    public void tick() {
        for (UUID playerId : selectedGifts.keySet().toArray(new UUID[0])) {
            Player bukkitPlayer = Bukkit.getPlayer(playerId);

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                destroy(playerId);
                continue;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                getSelectedGift(player);
            }
        }
    }

    public void clear(NewYearPlayer player) {
        if (selectedGifts.remove(player.getId()) != null) {
            send(player, null, true, "", null);
        }
    }

    public void destroy(UUID playerId) {
        selectedGifts.remove(playerId);
    }

    private Gift findGift(NewYearPlayer player, UUID giftId) {
        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> giftId.equals(gift.getId()))
                .findFirst()
                .orElse(null);
    }

    private void send(
            NewYearPlayer player,
            UUID requestId,
            boolean success,
            String message,
            Gift gift
    ) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        messageService.send(
                bukkitPlayer,
                DeliveryGiftSelectionPayload.CHANNEL,
                new DeliveryGiftSelectionPayload(
                        requestId,
                        success,
                        message,
                        gift
                )
        );
    }
}

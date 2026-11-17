package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

import java.util.UUID;

public class GiftSelectionManager implements Bean {

    private static final long TIMEOUT_NANOS = 5_000_000_000L;

    private Gift selectedGift;

    private UUID latestRequestId;
    private boolean pending;
    private long requestStartedAt;
    private InventoryMenu pendingMenu;

    @Override
    public void init() {
        MessageService.registerListener(
                DeliveryGiftSelectionPayload.class,
                DeliveryGiftSelectionPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> handleSelection(payload))
        );

        Enginex.registerEvent(
                GameTickPre.class,
                event -> tick()
        );
    }

    public void select(Gift gift, InventoryMenu menu) {
        if (gift == null || gift.getId() == null || pending) {
            return;
        }

        requestSelection(isSelected(gift) ? null : gift.getId(), menu);
    }

    public void unequip() {
        if (pending || selectedGift == null) {
            return;
        }

        requestSelection(null, null);
    }

    public boolean isSelected(Gift gift) {
        return gift != null && selectedGift != null && selectedGift.getId().equals(gift.getId());
    }

    private void requestSelection(UUID giftId, InventoryMenu menu) {
        latestRequestId = UUID.randomUUID();
        pending = true;
        pendingMenu = menu;
        requestStartedAt = System.nanoTime();

        try {
            MessageService.get().sendJson(
                    SelectDeliveryGiftPayload.CHANNEL,
                    new SelectDeliveryGiftPayload(
                            latestRequestId,
                            giftId
                    )
            );
        } catch (RuntimeException exception) {
            latestRequestId = null;
            finishPending();

            showError(
                    menu,
                    NewYearI18n.GIFT_GIFT_SELECTION_MANAGER_REQUEST_FAILED_RETRY
            );
        }
    }

    private void handleSelection(DeliveryGiftSelectionPayload payload) {
        if (payload == null) {
            return;
        }

        if (payload.getRequestId() == null) {
            selectedGift = payload.getGift();
            return;
        }

        if (!payload.getRequestId().equals(latestRequestId)) {
            return;
        }

        InventoryMenu menu = pendingMenu;
        boolean wasPending = pending;

        latestRequestId = null;
        finishPending();

        selectedGift = payload.getGift();

        if (!wasPending || menu == null || Enginex.getCurrentScreen() != menu) {
            return;
        }

        if (!payload.isSuccess()) {
            String message = payload.getMessage();

            showError(
                    menu,
                    message == null || message.isEmpty() ? NewYearI18n.GIFT_GIFT_SELECTION_MANAGER_SELECT_FAILED : message
            );
            return;
        }

        menu.close();
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null) {
            reset();
            return;
        }

        if (!pending || System.nanoTime() - requestStartedAt < TIMEOUT_NANOS) {
            return;
        }

        InventoryMenu menu = pendingMenu;

        finishPending();

        showError(
                menu,
                NewYearI18n.GIFT_GIFT_SELECTION_MANAGER_SERVER_TIMEOUT
        );
    }

    private void showError(InventoryMenu menu, String message) {
        if (menu != null && Enginex.getCurrentScreen() == menu) {
            menu.raiseError(message);
        }
    }

    private void finishPending() {
        pending = false;
        pendingMenu = null;
        requestStartedAt = 0;
    }

    private void reset() {
        selectedGift = null;
        latestRequestId = null;
        finishPending();
    }

    public Gift getSelectedGift() {
        return selectedGift;
    }

    public boolean isPending() {
        return pending;
    }

    @Override
    public void destroy() {
        reset();
    }
}

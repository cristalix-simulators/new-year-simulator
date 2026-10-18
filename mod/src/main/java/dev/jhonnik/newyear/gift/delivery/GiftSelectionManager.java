package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.daynight.DayNightPhase;
import dev.jhonnik.newyear.daynight.DayNightStatePayload;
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
    private boolean night;
    private long requestStartedAt;
    private InventoryMenu pendingMenu;

    @Override
    public void init() {
        MessageService.registerListener(
                DeliveryGiftSelectionPayload.class,
                DeliveryGiftSelectionPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> handleSelection(payload))
        );

        MessageService.registerListener(
                DayNightStatePayload.class,
                DayNightStatePayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    night = payload != null && payload.getPhase() == DayNightPhase.NIGHT;

                    if (!night) {
                        reset();
                    }
                })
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

        if (!night) {
            showError(menu, "Подарки можно брать в руки только ночью.");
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
                    "Не удалось отправить запрос. Попробуйте еще раз."
            );
        }
    }

    private void handleSelection(DeliveryGiftSelectionPayload payload) {
        if (payload == null) {
            return;
        }

        if (payload.getRequestId() == null) {
            selectedGift = night ? payload.getGift() : null;
            return;
        }

        if (!payload.getRequestId().equals(latestRequestId)) {
            return;
        }

        InventoryMenu menu = pendingMenu;
        boolean wasPending = pending;

        latestRequestId = null;
        finishPending();

        selectedGift = night ? payload.getGift() : null;

        if (!wasPending || menu == null || Enginex.getCurrentScreen() != menu) {
            return;
        }

        if (!payload.isSuccess()) {
            String message = payload.getMessage();

            showError(
                    menu,
                    message == null || message.isEmpty() ? "Не удалось выбрать подарок." : message
            );
            return;
        }

        menu.close();
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null) {
            night = false;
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
                "Сервер не ответил. Попробуйте выбрать подарок еще раз."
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
        night = false;
        reset();
    }
}
